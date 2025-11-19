using Azure.Core;
using Azure.Identity;
using ExchangeGraphReader.Config;
using Microsoft.Extensions.Logging;

namespace ExchangeGraphReader.Auth;

/// <summary>
/// Provides OAuth2 access tokens for Microsoft Graph API using client credentials flow
/// </summary>
public class GraphTokenProvider
{
    private readonly AzureAdConfig _config;
    private readonly ILogger<GraphTokenProvider> _logger;
    private readonly ClientSecretCredential _credential;

    public GraphTokenProvider(AzureAdConfig config, ILogger<GraphTokenProvider> logger)
    {
        _config = config ?? throw new ArgumentNullException(nameof(config));
        _logger = logger ?? throw new ArgumentNullException(nameof(logger));

        _credential = new ClientSecretCredential(
            _config.TenantId,
            _config.ClientId,
            _config.ClientSecret
        );
    }

    /// <summary>
    /// Acquires an access token for Microsoft Graph API
    /// </summary>
    /// <param name="cancellationToken">Cancellation token</param>
    /// <returns>Access token</returns>
    public async Task<string> GetAccessTokenAsync(CancellationToken cancellationToken = default)
    {
        try
        {
            _logger.LogInformation("Acquiring access token for Microsoft Graph API");

            var tokenRequestContext = new TokenRequestContext(
                scopes: _config.Scopes,
                tenantId: _config.TenantId
            );

            var token = await _credential.GetTokenAsync(tokenRequestContext, cancellationToken);

            _logger.LogInformation("Access token acquired successfully. Expires at: {ExpiresOn}", token.ExpiresOn);

            return token.Token;
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Failed to acquire access token");
            throw;
        }
    }

    /// <summary>
    /// Gets the credential for use with GraphServiceClient
    /// </summary>
    public ClientSecretCredential GetCredential() => _credential;
}
