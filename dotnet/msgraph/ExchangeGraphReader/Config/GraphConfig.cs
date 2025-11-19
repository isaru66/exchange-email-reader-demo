namespace ExchangeGraphReader.Config;

/// <summary>
/// Configuration for Microsoft Graph API
/// </summary>
public class GraphConfig
{
    /// <summary>
    /// Email address of the mailbox to access
    /// </summary>
    public string MailboxEmail { get; set; } = string.Empty;

    /// <summary>
    /// Maximum number of results to retrieve per request
    /// </summary>
    public int MaxResults { get; set; } = 50;

    /// <summary>
    /// Validates the configuration
    /// </summary>
    public void Validate()
    {
        if (string.IsNullOrWhiteSpace(MailboxEmail))
            throw new InvalidOperationException("Graph:MailboxEmail is required");

        if (MaxResults <= 0 || MaxResults > 1000)
            throw new InvalidOperationException("Graph:MaxResults must be between 1 and 1000");
    }
}
