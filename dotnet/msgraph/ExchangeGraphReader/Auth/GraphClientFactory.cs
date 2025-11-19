using ExchangeGraphReader.Config;
using Microsoft.Extensions.Logging;
using Microsoft.Graph;

namespace ExchangeGraphReader.Auth;

/// <summary>
/// Factory for creating authenticated Microsoft Graph clients
/// </summary>
public class GraphAuthenticatedClientFactory
{
    private readonly GraphTokenProvider _tokenProvider;
    private readonly ILogger<GraphAuthenticatedClientFactory> _logger;

    public GraphAuthenticatedClientFactory(GraphTokenProvider tokenProvider, ILogger<GraphAuthenticatedClientFactory> logger)
    {
        _tokenProvider = tokenProvider ?? throw new ArgumentNullException(nameof(tokenProvider));
        _logger = logger ?? throw new ArgumentNullException(nameof(logger));
    }

    /// <summary>
    /// Creates an authenticated GraphServiceClient instance
    /// </summary>
    /// <returns>Configured GraphServiceClient</returns>
    public GraphServiceClient CreateClient()
    {
        try
        {
            _logger.LogInformation("Creating Microsoft Graph client");

            var credential = _tokenProvider.GetCredential();

            var graphClient = new GraphServiceClient(credential);

            _logger.LogInformation("Microsoft Graph client created successfully");

            return graphClient;
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Failed to create Microsoft Graph client");
            throw;
        }
    }
}
