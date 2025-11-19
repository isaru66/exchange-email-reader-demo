using MailKit;
using MailKit.Net.Imap;
using MailKit.Search;
using MailKit.Security;
using MimeKit;
using Microsoft.Extensions.Logging;
using ExchangeImapReader.Config;
using ExchangeImapReader.Auth;

namespace ExchangeImapReader.Mail;

/// <summary>
/// Handles IMAP connection and email reading operations
/// </summary>
public class ImapMailReader : IDisposable
{
    private readonly ImapConfig _config;
    private readonly ImapOAuth2Authenticator _authenticator;
    private readonly ILogger<ImapMailReader> _logger;
    private ImapClient? _client;
    private bool _disposed;

    public ImapMailReader(
        ImapConfig config,
        ImapOAuth2Authenticator authenticator,
        ILogger<ImapMailReader> logger)
    {
        _config = config ?? throw new ArgumentNullException(nameof(config));
        _authenticator = authenticator ?? throw new ArgumentNullException(nameof(authenticator));
        _logger = logger ?? throw new ArgumentNullException(nameof(logger));

        _config.Validate();
    }

    /// <summary>
    /// Connects to the IMAP server
    /// </summary>
    public async Task ConnectAsync(CancellationToken cancellationToken = default)
    {
        if (_client != null && _client.IsConnected)
        {
            _logger.LogWarning("Already connected to IMAP server");
            return;
        }

        try
        {
            _client = new ImapClient();

            // Enable protocol logging for debugging
            _client.Timeout = _config.TimeoutSeconds * 1000;

            _logger.LogInformation("Connecting to IMAP server {Server}:{Port} (SSL: {UseSsl})",
                _config.Server, _config.Port, _config.UseSsl);

            var secureSocketOptions = _config.UseSsl
                ? SecureSocketOptions.SslOnConnect
                : SecureSocketOptions.None;

            await _client.ConnectAsync(_config.Server, _config.Port, secureSocketOptions, cancellationToken);

            _logger.LogInformation("Connected to IMAP server. Capabilities: {Capabilities}",
                string.Join(", ", _client.Capabilities));
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Failed to connect to IMAP server {Server}:{Port}", _config.Server, _config.Port);
            throw new InvalidOperationException($"Failed to connect to IMAP server: {ex.Message}", ex);
        }
    }

    /// <summary>
    /// Authenticates with the IMAP server using OAuth2
    /// </summary>
    public async Task AuthenticateAsync(CancellationToken cancellationToken = default)
    {
        if (_client == null)
            throw new InvalidOperationException("Must connect before authenticating");

        await _authenticator.AuthenticateAsync(_client, _config.MailboxEmail, cancellationToken);
    }

    /// <summary>
    /// Gets all available folders in the mailbox
    /// </summary>
    public async Task<IList<IMailFolder>> GetFoldersAsync(CancellationToken cancellationToken = default)
    {
        EnsureAuthenticated();

        try
        {
            _logger.LogInformation("Retrieving folder list");

            var personal = _client!.GetFolder(_client.PersonalNamespaces[0]);
            var folders = await personal.GetSubfoldersAsync(false, cancellationToken);

            _logger.LogInformation("Found {Count} folders", folders.Count);

            return folders.ToList();
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Failed to retrieve folders");
            throw;
        }
    }

    /// <summary>
    /// Reads messages from the Inbox
    /// </summary>
    /// <param name="maxMessages">Maximum number of messages to retrieve (0 for all)</param>
    public async Task<IList<MimeMessage>> ReadInboxAsync(int maxMessages = 10, CancellationToken cancellationToken = default)
    {
        return await ReadMessagesFromFolderAsync("INBOX", maxMessages, cancellationToken);
    }

    /// <summary>
    /// Reads messages from a specific folder
    /// </summary>
    /// <param name="folderName">Name of the folder to read from</param>
    /// <param name="maxMessages">Maximum number of messages to retrieve (0 for all)</param>
    public async Task<IList<MimeMessage>> ReadMessagesFromFolderAsync(
        string folderName,
        int maxMessages = 10,
        CancellationToken cancellationToken = default)
    {
        EnsureAuthenticated();

        if (string.IsNullOrWhiteSpace(folderName))
            throw new ArgumentException("Folder name is required", nameof(folderName));

        var messages = new List<MimeMessage>();

        try
        {
            _logger.LogInformation("Opening folder {FolderName}", folderName);

            var folder = await _client!.GetFolderAsync(folderName, cancellationToken);
            await folder.OpenAsync(FolderAccess.ReadOnly, cancellationToken);

            _logger.LogInformation("Folder {FolderName} contains {Count} messages", folderName, folder.Count);

            if (folder.Count == 0)
            {
                _logger.LogInformation("Folder is empty");
                return messages;
            }

            // Determine how many messages to retrieve
            var count = maxMessages > 0 ? Math.Min(maxMessages, folder.Count) : folder.Count;
            
            // Get the most recent messages first
            var startIndex = Math.Max(0, folder.Count - count);

            _logger.LogInformation("Retrieving {Count} messages starting from index {StartIndex}", count, startIndex);

            for (int i = startIndex; i < folder.Count; i++)
            {
                var message = await folder.GetMessageAsync(i, cancellationToken);
                messages.Add(message);
            }

            await folder.CloseAsync(false, cancellationToken);

            _logger.LogInformation("Successfully retrieved {Count} messages from {FolderName}", messages.Count, folderName);
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Failed to read messages from folder {FolderName}", folderName);
            throw;
        }

        return messages;
    }

    /// <summary>
    /// Searches for messages matching specific criteria
    /// </summary>
    public async Task<IList<MimeMessage>> SearchMessagesAsync(
        string folderName,
        SearchQuery searchQuery,
        int maxResults = 100,
        CancellationToken cancellationToken = default)
    {
        EnsureAuthenticated();

        var messages = new List<MimeMessage>();

        try
        {
            _logger.LogInformation("Searching messages in folder {FolderName}", folderName);

            var folder = await _client!.GetFolderAsync(folderName, cancellationToken);
            await folder.OpenAsync(FolderAccess.ReadOnly, cancellationToken);

            var uids = await folder.SearchAsync(searchQuery, cancellationToken);

            _logger.LogInformation("Search found {Count} matching messages", uids.Count);

            var count = maxResults > 0 ? Math.Min(maxResults, uids.Count) : uids.Count;

            for (int i = 0; i < count; i++)
            {
                var message = await folder.GetMessageAsync(uids[i], cancellationToken);
                messages.Add(message);
            }

            await folder.CloseAsync(false, cancellationToken);

            _logger.LogInformation("Retrieved {Count} messages from search results", messages.Count);
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Failed to search messages in folder {FolderName}", folderName);
            throw;
        }

        return messages;
    }

    /// <summary>
    /// Disconnects from the IMAP server
    /// </summary>
    public async Task DisconnectAsync(CancellationToken cancellationToken = default)
    {
        if (_client != null && _client.IsConnected)
        {
            _logger.LogInformation("Disconnecting from IMAP server");
            await _client.DisconnectAsync(true, cancellationToken);
            _logger.LogInformation("Disconnected from IMAP server");
        }
    }

    private void EnsureAuthenticated()
    {
        if (_client == null || !_client.IsConnected)
            throw new InvalidOperationException("Not connected to IMAP server");

        if (!_client.IsAuthenticated)
            throw new InvalidOperationException("Not authenticated with IMAP server");
    }

    public void Dispose()
    {
        if (_disposed)
            return;

        _client?.Dispose();
        _disposed = true;
    }
}
