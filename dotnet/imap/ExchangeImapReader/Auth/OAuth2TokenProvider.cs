using Microsoft.Identity.Client;
using Microsoft.Extensions.Logging;
using ExchangeImapReader.Config;

namespace ExchangeImapReader.Auth;

/// <summary>
/// Provides OAuth2 access tokens for Exchange Online IMAP authentication
/// </summary>
public class OAuth2TokenProvider
{
    private readonly AzureAdConfig _config;
    private readonly ILogger<OAuth2TokenProvider> _logger;
    private readonly IConfidentialClientApplication _app;

    public OAuth2TokenProvider(AzureAdConfig config, ILogger<OAuth2TokenProvider> logger)
    {
        _config = config ?? throw new ArgumentNullException(nameof(config));
        _logger = logger ?? throw new ArgumentNullException(nameof(logger));

        // Validate configuration
        _config.Validate();

        // Build MSAL confidential client application
        _app = ConfidentialClientApplicationBuilder
            .Create(_config.ClientId)
            .WithClientSecret(_config.ClientSecret)
            .WithAuthority(new Uri($"https://login.microsoftonline.com/{_config.TenantId}"))
            .Build();

        _logger.LogInformation("OAuth2TokenProvider initialized for tenant {TenantId}", _config.TenantId);
    }

    /// <summary>
    /// Acquires an OAuth2 access token using client credentials flow
    /// </summary>
    /// <returns>Access token</returns>
    public async Task<string> GetAccessTokenAsync(CancellationToken cancellationToken = default)
    {
        try
        {
            _logger.LogDebug("Acquiring access token for scope {Scope}", _config.Scope);

            var result = await _app
                .AcquireTokenForClient(new[] { _config.Scope })
                .ExecuteAsync(cancellationToken);

            _logger.LogInformation("Successfully acquired access token. Expires at {ExpiresOn}", result.ExpiresOn);

            return result.AccessToken;
        }
        catch (MsalServiceException ex)
        {
            _logger.LogError(ex, "Failed to acquire token from Azure AD. Error: {ErrorCode} - {Message}", 
                ex.ErrorCode, ex.Message);
            throw new InvalidOperationException($"Failed to acquire OAuth2 token: {ex.Message}", ex);
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Unexpected error acquiring access token");
            throw;
        }
    }

    /// <summary>
    /// Gets the Base64-encoded OAuth2 token formatted for IMAP XOAUTH2 SASL mechanism
    /// Format: user=email^Aauth=Bearer token^A^A (where ^A is ASCII 1)
    /// </summary>
    /// <param name="mailboxEmail">Email address of the mailbox to access</param>
    /// <param name="cancellationToken">Cancellation token</param>
    /// <returns>Base64-encoded SASL token string</returns>
    public async Task<string> GetBase64EncodedTokenAsync(string mailboxEmail, CancellationToken cancellationToken = default)
    {
        if (string.IsNullOrWhiteSpace(mailboxEmail))
            throw new ArgumentException("Mailbox email is required", nameof(mailboxEmail));

        var accessToken = await GetAccessTokenAsync(cancellationToken);

        // Format: user=email\x01auth=Bearer token\x01\x01
        var authString = $"user={mailboxEmail}\x01auth=Bearer {accessToken}\x01\x01";
        var encodedAuth = Convert.ToBase64String(System.Text.Encoding.UTF8.GetBytes(authString));

        _logger.LogDebug("Generated Base64-encoded SASL token for mailbox {MailboxEmail}", mailboxEmail);

        return encodedAuth;
    }
}
