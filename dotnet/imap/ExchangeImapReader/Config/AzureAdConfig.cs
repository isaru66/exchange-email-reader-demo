namespace ExchangeImapReader.Config;

/// <summary>
/// Configuration for Azure AD authentication
/// </summary>
public class AzureAdConfig
{
    /// <summary>
    /// Azure AD Tenant ID
    /// </summary>
    public string TenantId { get; set; } = string.Empty;

    /// <summary>
    /// Azure AD Application (Client) ID
    /// </summary>
    public string ClientId { get; set; } = string.Empty;

    /// <summary>
    /// Azure AD Client Secret
    /// </summary>
    public string ClientSecret { get; set; } = string.Empty;

    /// <summary>
    /// OAuth2 Scope for Exchange Online
    /// Default: https://outlook.office365.com/.default
    /// </summary>
    public string Scope { get; set; } = "https://outlook.office365.com/.default";

    /// <summary>
    /// Validates the configuration
    /// </summary>
    public void Validate()
    {
        if (string.IsNullOrWhiteSpace(TenantId))
            throw new InvalidOperationException("AzureAd:TenantId is required");

        if (string.IsNullOrWhiteSpace(ClientId))
            throw new InvalidOperationException("AzureAd:ClientId is required");

        if (string.IsNullOrWhiteSpace(ClientSecret))
            throw new InvalidOperationException("AzureAd:ClientSecret is required");

        if (string.IsNullOrWhiteSpace(Scope))
            throw new InvalidOperationException("AzureAd:Scope is required");
    }
}
