using Microsoft.Extensions.Logging;
using Microsoft.Graph.Models;

namespace ExchangeGraphReader.Mail;

/// <summary>
/// Processes and displays email messages from Microsoft Graph API
/// </summary>
public class MessageProcessor
{
    private readonly ILogger<MessageProcessor> _logger;

    public MessageProcessor(ILogger<MessageProcessor> logger)
    {
        _logger = logger ?? throw new ArgumentNullException(nameof(logger));
    }

    /// <summary>
    /// Displays a summary of a message
    /// </summary>
    public void DisplayMessageSummary(Message message)
    {
        if (message == null)
        {
            _logger.LogWarning("Attempted to display null message");
            return;
        }

        Console.WriteLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        Console.WriteLine($"📧 Subject: {message.Subject ?? "(No Subject)"}");
        Console.WriteLine($"📨 From: {GetEmailAddress(message.From)}");
        Console.WriteLine($"📅 Received: {message.ReceivedDateTime?.ToLocalTime():yyyy-MM-dd HH:mm:ss}");
        Console.WriteLine($"🔖 Status: {(message.IsRead == true ? "Read" : "Unread")}");
        
        if (message.Importance != null && message.Importance != Importance.Normal)
        {
            Console.WriteLine($"⚠️  Importance: {message.Importance}");
        }

        if (message.HasAttachments == true)
        {
            Console.WriteLine($"📎 Has Attachments: Yes");
        }

        if (!string.IsNullOrWhiteSpace(message.BodyPreview))
        {
            var preview = message.BodyPreview.Length > 200 
                ? message.BodyPreview.Substring(0, 200) + "..." 
                : message.BodyPreview;
            Console.WriteLine($"📄 Preview: {preview}");
        }

        Console.WriteLine($"🆔 Message ID: {message.Id}");
        Console.WriteLine();
    }

    /// <summary>
    /// Displays full message details including body
    /// </summary>
    public void DisplayMessageDetails(Message message)
    {
        if (message == null)
        {
            _logger.LogWarning("Attempted to display null message");
            return;
        }

        Console.WriteLine("╔═══════════════════════════════════════════════════════════════════╗");
        Console.WriteLine("║                        MESSAGE DETAILS                            ║");
        Console.WriteLine("╚═══════════════════════════════════════════════════════════════════╝");
        Console.WriteLine();
        Console.WriteLine($"Subject: {message.Subject ?? "(No Subject)"}");
        Console.WriteLine($"From: {GetEmailAddress(message.From)}");
        
        if (message.ToRecipients != null && message.ToRecipients.Any())
        {
            Console.WriteLine($"To: {string.Join(", ", message.ToRecipients.Select(GetEmailAddress))}");
        }

        if (message.CcRecipients != null && message.CcRecipients.Any())
        {
            Console.WriteLine($"Cc: {string.Join(", ", message.CcRecipients.Select(GetEmailAddress))}");
        }

        Console.WriteLine($"Received: {message.ReceivedDateTime?.ToLocalTime():yyyy-MM-dd HH:mm:ss}");
        Console.WriteLine($"Status: {(message.IsRead == true ? "Read" : "Unread")}");
        Console.WriteLine($"Importance: {message.Importance}");
        Console.WriteLine($"Has Attachments: {(message.HasAttachments == true ? "Yes" : "No")}");
        Console.WriteLine($"Message ID: {message.Id}");
        Console.WriteLine();
        Console.WriteLine("─────────────────────────────────────────────────────────────────────");
        Console.WriteLine("MESSAGE BODY:");
        Console.WriteLine("─────────────────────────────────────────────────────────────────────");
        
        if (message.Body != null)
        {
            var bodyContent = message.Body.Content ?? string.Empty;
            
            if (message.Body.ContentType == BodyType.Html)
            {
                // For HTML, just show a preview or strip tags
                Console.WriteLine("[HTML Content]");
                Console.WriteLine(StripHtmlTags(bodyContent));
            }
            else
            {
                Console.WriteLine(bodyContent);
            }
        }
        else
        {
            Console.WriteLine("(No body content)");
        }

        Console.WriteLine();
        Console.WriteLine("═══════════════════════════════════════════════════════════════════");
        Console.WriteLine();
    }

    /// <summary>
    /// Displays a list of message summaries
    /// </summary>
    public void DisplayMessageList(List<Message> messages)
    {
        if (messages == null || messages.Count == 0)
        {
            Console.WriteLine("No messages found.");
            return;
        }

        Console.WriteLine($"\n📬 Found {messages.Count} message(s):\n");

        for (int i = 0; i < messages.Count; i++)
        {
            Console.WriteLine($"[{i + 1}] {messages[i].Subject ?? "(No Subject)"} - From: {GetEmailAddress(messages[i].From)} - {messages[i].ReceivedDateTime?.ToLocalTime():yyyy-MM-dd HH:mm}");
        }

        Console.WriteLine();
    }

    /// <summary>
    /// Displays mail folders
    /// </summary>
    public void DisplayFolders(List<MailFolder> folders)
    {
        if (folders == null || folders.Count == 0)
        {
            Console.WriteLine("No folders found.");
            return;
        }

        Console.WriteLine($"\n📁 Found {folders.Count} folder(s):\n");

        foreach (var folder in folders)
        {
            var unreadInfo = folder.UnreadItemCount > 0 
                ? $" ({folder.UnreadItemCount} unread)" 
                : string.Empty;
            
            Console.WriteLine($"  📂 {folder.DisplayName} - {folder.TotalItemCount} item(s){unreadInfo}");
            Console.WriteLine($"     ID: {folder.Id}");
        }

        Console.WriteLine();
    }

    /// <summary>
    /// Displays attachment information
    /// </summary>
    public void DisplayAttachments(List<Attachment> attachments)
    {
        if (attachments == null || attachments.Count == 0)
        {
            Console.WriteLine("No attachments found.");
            return;
        }

        Console.WriteLine($"\n📎 Found {attachments.Count} attachment(s):\n");

        foreach (var attachment in attachments)
        {
            Console.WriteLine($"  📄 {attachment.Name}");
            Console.WriteLine($"     Type: {attachment.ContentType}");
            Console.WriteLine($"     Size: {FormatFileSize(attachment.Size ?? 0)}");
            Console.WriteLine($"     ID: {attachment.Id}");
            Console.WriteLine();
        }
    }

    /// <summary>
    /// Gets email address from recipient
    /// </summary>
    private string GetEmailAddress(Recipient? recipient)
    {
        if (recipient?.EmailAddress == null)
            return "(Unknown)";

        var name = recipient.EmailAddress.Name;
        var address = recipient.EmailAddress.Address;

        if (!string.IsNullOrWhiteSpace(name) && name != address)
            return $"{name} <{address}>";

        return address ?? "(Unknown)";
    }

    /// <summary>
    /// Strips HTML tags from content for simple display
    /// </summary>
    private string StripHtmlTags(string html)
    {
        if (string.IsNullOrWhiteSpace(html))
            return string.Empty;

        // Simple HTML tag removal (for basic display purposes)
        var text = System.Text.RegularExpressions.Regex.Replace(html, "<.*?>", string.Empty);
        text = System.Net.WebUtility.HtmlDecode(text);
        
        // Limit output length
        return text.Length > 1000 ? text.Substring(0, 1000) + "\n... (truncated)" : text;
    }

    /// <summary>
    /// Formats file size in human-readable format
    /// </summary>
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
