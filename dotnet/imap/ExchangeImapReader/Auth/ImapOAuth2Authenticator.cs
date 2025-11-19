using MailKit.Net.Imap;
using MailKit.Security;
using Microsoft.Extensions.Logging;

namespace ExchangeImapReader.Auth;

/// <summary>
/// Handles OAuth2 authentication for IMAP connections
/// </summary>
public class ImapOAuth2Authenticator
{
    private readonly OAuth2TokenProvider _tokenProvider;
    private readonly ILogger<ImapOAuth2Authenticator> _logger;

    public ImapOAuth2Authenticator(OAuth2TokenProvider tokenProvider, ILogger<ImapOAuth2Authenticator> logger)
    {
        _tokenProvider = tokenProvider ?? throw new ArgumentNullException(nameof(tokenProvider));
        _logger = logger ?? throw new ArgumentNullException(nameof(logger));
    }

    /// <summary>
    /// Authenticates an IMAP client using OAuth2
    /// </summary>
    /// <param name="client">The IMAP client to authenticate</param>
    /// <param name="mailboxEmail">Email address of the mailbox to access</param>
    /// <param name="cancellationToken">Cancellation token</param>
    public async Task AuthenticateAsync(ImapClient client, string mailboxEmail, CancellationToken cancellationToken = default)
    {
        if (client == null)
            throw new ArgumentNullException(nameof(client));

        if (string.IsNullOrWhiteSpace(mailboxEmail))
            throw new ArgumentException("Mailbox email is required", nameof(mailboxEmail));

        if (!client.IsConnected)
            throw new InvalidOperationException("IMAP client must be connected before authentication");

        try
        {
            _logger.LogInformation("Authenticating to mailbox {MailboxEmail} using OAuth2", mailboxEmail);

            // Get access token from Azure AD
            var accessToken = await _tokenProvider.GetAccessTokenAsync(cancellationToken);

            // Use MailKit's SASL OAuth2 mechanism
            var oauth2 = new SaslMechanismOAuth2(mailboxEmail, accessToken);
            
            await client.AuthenticateAsync(oauth2, cancellationToken);

            _logger.LogInformation("Successfully authenticated to mailbox {MailboxEmail}", mailboxEmail);
        }
        catch (AuthenticationException ex)
        {
            _logger.LogError(ex, "OAuth2 authentication failed for mailbox {MailboxEmail}. " +
                "Verify service principal has correct permissions and mailbox access.", mailboxEmail);
            throw new InvalidOperationException(
                $"Failed to authenticate to mailbox {mailboxEmail}. " +
                $"Ensure the service principal has 'Exchange.ManageAsApp' permission " +
                $"and appropriate mailbox access rights.", ex);
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Unexpected error during OAuth2 authentication for mailbox {MailboxEmail}", mailboxEmail);
            throw;
        }
    }
}
