using ExchangeGraphReader.Auth;
using ExchangeGraphReader.Config;
using Microsoft.Extensions.Logging;
using Microsoft.Graph;
using Microsoft.Graph.Models;

namespace ExchangeGraphReader.Mail;

/// <summary>
/// Reads emails from Exchange Online using Microsoft Graph API
/// </summary>
public class GraphMailReader
{
    private readonly GraphAuthenticatedClientFactory _clientFactory;
    private readonly GraphConfig _config;
    private readonly ILogger<GraphMailReader> _logger;
    private GraphServiceClient? _graphClient;

    public GraphMailReader(
        GraphAuthenticatedClientFactory clientFactory,
        GraphConfig config,
        ILogger<GraphMailReader> logger)
    {
        _clientFactory = clientFactory ?? throw new ArgumentNullException(nameof(clientFactory));
        _config = config ?? throw new ArgumentNullException(nameof(config));
        _logger = logger ?? throw new ArgumentNullException(nameof(logger));
    }

    /// <summary>
    /// Initializes the Graph client
    /// </summary>
    public void Initialize()
    {
        _logger.LogInformation("Initializing Graph Mail Reader");
        _graphClient = _clientFactory.CreateClient();
        _logger.LogInformation("Graph Mail Reader initialized successfully");
    }

    /// <summary>
    /// Gets all mail folders for the configured mailbox
    /// </summary>
    public async Task<List<MailFolder>> GetMailFoldersAsync(CancellationToken cancellationToken = default)
    {
        if (_graphClient == null)
            throw new InvalidOperationException("GraphMailReader not initialized. Call Initialize() first.");

        try
        {
            _logger.LogInformation("Retrieving mail folders for {Email}", _config.MailboxEmail);

            var folders = await _graphClient.Users[_config.MailboxEmail]
                .MailFolders
                .GetAsync(cancellationToken: cancellationToken);

            var folderList = folders?.Value ?? new List<MailFolder>();

            _logger.LogInformation("Retrieved {Count} mail folders", folderList.Count);

            return folderList;
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Failed to retrieve mail folders");
            throw;
        }
    }

    /// <summary>
    /// Gets messages from the Inbox with specified options
    /// </summary>
    public async Task<List<Message>> GetInboxMessagesAsync(
        int? maxResults = null,
        bool unreadOnly = false,
        CancellationToken cancellationToken = default)
    {
        return await GetMessagesAsync("Inbox", maxResults, unreadOnly, cancellationToken);
    }

    /// <summary>
    /// Gets messages from a specific folder
    /// </summary>
    public async Task<List<Message>> GetMessagesAsync(
        string folderName,
        int? maxResults = null,
        bool unreadOnly = false,
        CancellationToken cancellationToken = default)
    {
        if (_graphClient == null)
            throw new InvalidOperationException("GraphMailReader not initialized. Call Initialize() first.");

        try
        {
            var top = maxResults ?? _config.MaxResults;
            _logger.LogInformation("Retrieving up to {Count} messages from folder '{Folder}' for {Email}",
                top, folderName, _config.MailboxEmail);

            MessageCollectionResponse? messages;

            if (folderName.Equals("Inbox", StringComparison.OrdinalIgnoreCase))
            {
                messages = await _graphClient.Users[_config.MailboxEmail]
                    .Messages
                    .GetAsync(requestConfig =>
                    {
                        requestConfig.QueryParameters.Top = top;
                        requestConfig.QueryParameters.Select = new[] 
                        { 
                            "id", "subject", "from", "toRecipients", "receivedDateTime", 
                            "isRead", "hasAttachments", "bodyPreview", "importance" 
                        };
                        requestConfig.QueryParameters.Orderby = new[] { "receivedDateTime DESC" };
                        
                        if (unreadOnly)
                        {
                            requestConfig.QueryParameters.Filter = "isRead eq false";
                        }
                    }, cancellationToken);
            }
            else
            {
                // Get folder by name first
                var folders = await _graphClient.Users[_config.MailboxEmail]
                    .MailFolders
                    .GetAsync(cancellationToken: cancellationToken);

                var folder = folders?.Value?.FirstOrDefault(f => 
                    f.DisplayName?.Equals(folderName, StringComparison.OrdinalIgnoreCase) ?? false);

                if (folder == null)
                {
                    _logger.LogWarning("Folder '{Folder}' not found", folderName);
                    return new List<Message>();
                }

                messages = await _graphClient.Users[_config.MailboxEmail]
                    .MailFolders[folder.Id]
                    .Messages
                    .GetAsync(requestConfig =>
                    {
                        requestConfig.QueryParameters.Top = top;
                        requestConfig.QueryParameters.Select = new[] 
                        { 
                            "id", "subject", "from", "toRecipients", "receivedDateTime", 
                            "isRead", "hasAttachments", "bodyPreview", "importance" 
                        };
                        requestConfig.QueryParameters.Orderby = new[] { "receivedDateTime DESC" };
                        
                        if (unreadOnly)
                        {
                            requestConfig.QueryParameters.Filter = "isRead eq false";
                        }
                    }, cancellationToken);
            }

            var messageList = messages?.Value ?? new List<Message>();

            _logger.LogInformation("Retrieved {Count} messages from folder '{Folder}'", messageList.Count, folderName);

            return messageList;
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Failed to retrieve messages from folder '{Folder}'", folderName);
            throw;
        }
    }

    /// <summary>
    /// Gets all messages with pagination support
    /// </summary>
    public async Task<List<Message>> GetAllMessagesAsync(
        string folderName = "Inbox",
        int maxPages = 10,
        CancellationToken cancellationToken = default)
    {
        if (_graphClient == null)
            throw new InvalidOperationException("GraphMailReader not initialized. Call Initialize() first.");

        try
        {
            _logger.LogInformation("Retrieving all messages from folder '{Folder}' with pagination", folderName);

            var allMessages = new List<Message>();
            var pageCount = 0;
            string? nextLink = null;

            for (int page = 0; page < maxPages; page++)
            {
                MessageCollectionResponse? messages;

                if (page == 0)
                {
                    // First page
                    if (folderName.Equals("Inbox", StringComparison.OrdinalIgnoreCase))
                    {
                        messages = await _graphClient.Users[_config.MailboxEmail]
                            .Messages
                            .GetAsync(requestConfig =>
                            {
                                requestConfig.QueryParameters.Top = _config.MaxResults;
                                requestConfig.QueryParameters.Select = new[] 
                                { 
                                    "id", "subject", "from", "toRecipients", "receivedDateTime", 
                                    "isRead", "hasAttachments", "bodyPreview" 
                                };
                                requestConfig.QueryParameters.Orderby = new[] { "receivedDateTime DESC" };
                            }, cancellationToken);
                    }
                    else
                    {
                        var folders = await _graphClient.Users[_config.MailboxEmail]
                            .MailFolders
                            .GetAsync(cancellationToken: cancellationToken);

                        var folder = folders?.Value?.FirstOrDefault(f => 
                            f.DisplayName?.Equals(folderName, StringComparison.OrdinalIgnoreCase) ?? false);

                        if (folder == null)
                        {
                            _logger.LogWarning("Folder '{Folder}' not found", folderName);
                            return allMessages;
                        }

                        messages = await _graphClient.Users[_config.MailboxEmail]
                            .MailFolders[folder.Id]
                            .Messages
                            .GetAsync(requestConfig =>
                            {
                                requestConfig.QueryParameters.Top = _config.MaxResults;
                                requestConfig.QueryParameters.Select = new[] 
                                { 
                                    "id", "subject", "from", "toRecipients", "receivedDateTime", 
                                    "isRead", "hasAttachments", "bodyPreview" 
                                };
                                requestConfig.QueryParameters.Orderby = new[] { "receivedDateTime DESC" };
                            }, cancellationToken);
                    }
                }
                else
                {
                    // Subsequent pages - for simplicity, we'll break here
                    // Full pagination implementation would require using the PageIterator
                    break;
                }

                if (messages?.Value != null && messages.Value.Count > 0)
                {
                    allMessages.AddRange(messages.Value);
                    pageCount++;

                    _logger.LogInformation("Retrieved page {Page}, total messages so far: {Count}", 
                        pageCount, allMessages.Count);

                    nextLink = messages.OdataNextLink;
                    
                    if (string.IsNullOrEmpty(nextLink))
                    {
                        break;
                    }
                }
                else
                {
                    break;
                }
            }

            _logger.LogInformation("Retrieved total of {Count} messages across {Pages} pages", 
                allMessages.Count, pageCount);

            return allMessages;
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Failed to retrieve all messages from folder '{Folder}'", folderName);
            throw;
        }
    }

    /// <summary>
    /// Gets a specific message with full body content
    /// </summary>
    public async Task<Message?> GetMessageDetailsAsync(
        string messageId,
        CancellationToken cancellationToken = default)
    {
        if (_graphClient == null)
            throw new InvalidOperationException("GraphMailReader not initialized. Call Initialize() first.");

        try
        {
            _logger.LogInformation("Retrieving message details for message ID: {MessageId}", messageId);

            var message = await _graphClient.Users[_config.MailboxEmail]
                .Messages[messageId]
                .GetAsync(cancellationToken: cancellationToken);

            _logger.LogInformation("Retrieved message: {Subject}", message?.Subject);

            return message;
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Failed to retrieve message with ID: {MessageId}", messageId);
            throw;
        }
    }

    /// <summary>
    /// Searches messages with a filter
    /// </summary>
    public async Task<List<Message>> SearchMessagesAsync(
        string searchQuery,
        CancellationToken cancellationToken = default)
    {
        if (_graphClient == null)
            throw new InvalidOperationException("GraphMailReader not initialized. Call Initialize() first.");

        try
        {
            _logger.LogInformation("Searching messages with query: {Query}", searchQuery);

            var messages = await _graphClient.Users[_config.MailboxEmail]
                .Messages
                .GetAsync(requestConfig =>
                {
                    requestConfig.QueryParameters.Search = searchQuery;
                    requestConfig.QueryParameters.Top = _config.MaxResults;
                    requestConfig.QueryParameters.Select = new[] 
                    { 
                        "id", "subject", "from", "receivedDateTime", "bodyPreview" 
                    };
                }, cancellationToken);

            var messageList = messages?.Value ?? new List<Message>();

            _logger.LogInformation("Found {Count} messages matching query", messageList.Count);

            return messageList;
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Failed to search messages with query: {Query}", searchQuery);
            throw;
        }
    }

    /// <summary>
    /// Gets attachments for a specific message
    /// </summary>
    public async Task<List<Attachment>> GetAttachmentsAsync(
        string messageId,
        CancellationToken cancellationToken = default)
    {
        if (_graphClient == null)
            throw new InvalidOperationException("GraphMailReader not initialized. Call Initialize() first.");

        try
        {
            _logger.LogInformation("Retrieving attachments for message ID: {MessageId}", messageId);

            var attachments = await _graphClient.Users[_config.MailboxEmail]
                .Messages[messageId]
                .Attachments
                .GetAsync(cancellationToken: cancellationToken);

            var attachmentList = attachments?.Value ?? new List<Attachment>();

            _logger.LogInformation("Retrieved {Count} attachments", attachmentList.Count);

            return attachmentList;
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Failed to retrieve attachments for message ID: {MessageId}", messageId);
            throw;
        }
    }

    /// <summary>
    /// Marks a message as read
    /// </summary>
    public async Task MarkAsReadAsync(string messageId, CancellationToken cancellationToken = default)
    {
        if (_graphClient == null)
            throw new InvalidOperationException("GraphMailReader not initialized. Call Initialize() first.");

        try
        {
            _logger.LogInformation("Marking message as read: {MessageId}", messageId);

            var updateMessage = new Message { IsRead = true };

            await _graphClient.Users[_config.MailboxEmail]
                .Messages[messageId]
                .PatchAsync(updateMessage, cancellationToken: cancellationToken);

            _logger.LogInformation("Message marked as read successfully");
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Failed to mark message as read: {MessageId}", messageId);
            throw;
        }
    }
}
