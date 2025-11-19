namespace ExchangeImapReader.Config;

/// <summary>
/// Configuration for IMAP connection
/// </summary>
public class ImapConfig
{
    /// <summary>
    /// IMAP server hostname
    /// Default: outlook.office365.com
    /// </summary>
    public string Server { get; set; } = "outlook.office365.com";

    /// <summary>
    /// IMAP server port
    /// Default: 993 (SSL/TLS)
    /// </summary>
    public int Port { get; set; } = 993;

    /// <summary>
    /// Whether to use SSL/TLS
    /// Default: true
    /// </summary>
    public bool UseSsl { get; set; } = true;

    /// <summary>
    /// Email address of the mailbox to access
    /// </summary>
    public string MailboxEmail { get; set; } = string.Empty;

    /// <summary>
    /// Connection timeout in seconds
    /// Default: 30 seconds
    /// </summary>
    public int TimeoutSeconds { get; set; } = 30;

    /// <summary>
    /// Validates the configuration
    /// </summary>
    public void Validate()
    {
        if (string.IsNullOrWhiteSpace(Server))
            throw new InvalidOperationException("Imap:Server is required");

        if (Port <= 0 || Port > 65535)
            throw new InvalidOperationException("Imap:Port must be between 1 and 65535");

        if (string.IsNullOrWhiteSpace(MailboxEmail))
            throw new InvalidOperationException("Imap:MailboxEmail is required");

        if (TimeoutSeconds <= 0)
            throw new InvalidOperationException("Imap:TimeoutSeconds must be greater than 0");
    }
}
