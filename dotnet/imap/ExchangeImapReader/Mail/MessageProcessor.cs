using MimeKit;
using Microsoft.Extensions.Logging;
using System.Text;

namespace ExchangeImapReader.Mail;

/// <summary>
/// Processes and displays email message content
/// </summary>
public class MessageProcessor
{
    private readonly ILogger<MessageProcessor> _logger;

    public MessageProcessor(ILogger<MessageProcessor> logger)
    {
        _logger = logger ?? throw new ArgumentNullException(nameof(logger));
    }

    /// <summary>
    /// Processes and displays message information
    /// </summary>
    public void ProcessMessage(MimeMessage message, int messageNumber = 0)
    {
        if (message == null)
            throw new ArgumentNullException(nameof(message));

        try
        {
            Console.WriteLine();
            Console.WriteLine(new string('=', 80));
            if (messageNumber > 0)
                Console.WriteLine($"MESSAGE #{messageNumber}");
            Console.WriteLine(new string('=', 80));

            // Display headers
            Console.WriteLine($"From:        {message.From}");
            Console.WriteLine($"To:          {message.To}");
            
            if (message.Cc.Count > 0)
                Console.WriteLine($"Cc:          {message.Cc}");

            Console.WriteLine($"Subject:     {message.Subject}");
            Console.WriteLine($"Date:        {message.Date}");
            Console.WriteLine($"Message-ID:  {message.MessageId}");

            // Display importance/priority if set
            if (message.Importance != MessageImportance.Normal)
                Console.WriteLine($"Importance:  {message.Importance}");

            if (message.Priority != MessagePriority.Normal)
                Console.WriteLine($"Priority:    {message.Priority}");

            // Display attachments info
            var attachments = GetAttachments(message);
            if (attachments.Any())
            {
                Console.WriteLine($"Attachments: {attachments.Count}");
                foreach (var attachment in attachments)
                {
                    Console.WriteLine($"  - {attachment.ContentType.Name} ({FormatFileSize(attachment.ContentType.Name?.Length ?? 0)})");
                }
            }

            Console.WriteLine(new string('-', 80));

            // Display body
            var textBody = GetTextBody(message);
            if (!string.IsNullOrWhiteSpace(textBody))
            {
                Console.WriteLine("BODY (Plain Text):");
                Console.WriteLine(textBody);
            }
            else
            {
                var htmlBody = GetHtmlBody(message);
                if (!string.IsNullOrWhiteSpace(htmlBody))
                {
                    Console.WriteLine("BODY (HTML - truncated):");
                    var truncated = htmlBody.Length > 500 ? htmlBody.Substring(0, 500) + "..." : htmlBody;
                    Console.WriteLine(truncated);
                }
                else
                {
                    Console.WriteLine("(No body content)");
                }
            }

            Console.WriteLine(new string('=', 80));
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Error processing message");
            Console.WriteLine($"Error processing message: {ex.Message}");
        }
    }

    /// <summary>
    /// Gets the plain text body of the message
    /// </summary>
    public string GetTextBody(MimeMessage message)
    {
        if (message == null)
            return string.Empty;

        return message.TextBody ?? string.Empty;
    }

    /// <summary>
    /// Gets the HTML body of the message
    /// </summary>
    public string GetHtmlBody(MimeMessage message)
    {
        if (message == null)
            return string.Empty;

        return message.HtmlBody ?? string.Empty;
    }

    /// <summary>
    /// Gets all attachments from the message
    /// </summary>
    public List<MimePart> GetAttachments(MimeMessage message)
    {
        if (message == null)
            return new List<MimePart>();

        var attachments = new List<MimePart>();

        foreach (var attachment in message.Attachments)
        {
            if (attachment is MimePart mimePart)
            {
                attachments.Add(mimePart);
            }
        }

        return attachments;
    }

    /// <summary>
    /// Saves attachments to a directory
    /// </summary>
    public async Task SaveAttachmentsAsync(MimeMessage message, string directory, CancellationToken cancellationToken = default)
    {
        if (message == null)
            throw new ArgumentNullException(nameof(message));

        if (string.IsNullOrWhiteSpace(directory))
            throw new ArgumentException("Directory path is required", nameof(directory));

        if (!message.Attachments.Any())
        {
            _logger.LogInformation("Message has no attachments");
            return;
        }

        try
        {
            // Create directory if it doesn't exist
            Directory.CreateDirectory(directory);

            _logger.LogInformation("Saving {Count} attachments to {Directory}", message.Attachments.Count(), directory);

            foreach (var attachment in message.Attachments)
            {
                if (attachment is MimePart mimePart)
                {
                    var fileName = mimePart.FileName ?? $"attachment_{Guid.NewGuid()}";
                    var filePath = Path.Combine(directory, SanitizeFileName(fileName));

                    using (var stream = File.Create(filePath))
                    {
                        await mimePart.Content.DecodeToAsync(stream, cancellationToken);
                    }

                    _logger.LogInformation("Saved attachment: {FileName}", fileName);
                    Console.WriteLine($"Saved attachment: {filePath}");
                }
            }
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Failed to save attachments");
            throw;
        }
    }

    /// <summary>
    /// Displays a summary of multiple messages
    /// </summary>
    public void DisplayMessagesSummary(IList<MimeMessage> messages)
    {
        if (messages == null || !messages.Any())
        {
            Console.WriteLine("No messages to display");
            return;
        }

        Console.WriteLine();
        Console.WriteLine($"Total Messages: {messages.Count}");
        Console.WriteLine(new string('=', 120));
        Console.WriteLine($"{"#",-5} {"Date",-20} {"From",-30} {"Subject",-50}");
        Console.WriteLine(new string('-', 120));

        for (int i = 0; i < messages.Count; i++)
        {
            var msg = messages[i];
            var from = msg.From.ToString();
            var subject = msg.Subject ?? "(No Subject)";

            // Truncate if too long
            if (from.Length > 28)
                from = from.Substring(0, 25) + "...";

            if (subject.Length > 48)
                subject = subject.Substring(0, 45) + "...";

            Console.WriteLine($"{i + 1,-5} {msg.Date.LocalDateTime,-20:yyyy-MM-dd HH:mm:ss} {from,-30} {subject,-50}");
        }

        Console.WriteLine(new string('=', 120));
    }

    /// <summary>
    /// Extracts email addresses from a message
    /// </summary>
    public List<string> GetEmailAddresses(MimeMessage message)
    {
        var emails = new List<string>();

        if (message == null)
            return emails;

        foreach (var mailbox in message.From.Mailboxes)
            emails.Add(mailbox.Address);

        foreach (var mailbox in message.To.Mailboxes)
            emails.Add(mailbox.Address);

        foreach (var mailbox in message.Cc.Mailboxes)
            emails.Add(mailbox.Address);

        return emails.Distinct().ToList();
    }

    private string SanitizeFileName(string fileName)
    {
        var invalidChars = Path.GetInvalidFileNameChars();
        var sanitized = new StringBuilder(fileName);

        foreach (var c in invalidChars)
        {
            sanitized.Replace(c, '_');
        }

        return sanitized.ToString();
    }

    private string FormatFileSize(long bytes)
    {
        string[] sizes = { "B", "KB", "MB", "GB", "TB" };
        double len = bytes;
        int order = 0;

        while (len >= 1024 && order < sizes.Length - 1)
        {
            order++;
            len = len / 1024;
        }

        return $"{len:0.##} {sizes[order]}";
    }
}
