using ExchangeGraphReader.Auth;
using ExchangeGraphReader.Config;
using ExchangeGraphReader.Mail;
using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.Logging;

namespace ExchangeGraphReader;

class Program
{
    static async Task<int> Main(string[] args)
    {
        try
        {
            // Build configuration
            var configuration = new ConfigurationBuilder()
                .SetBasePath(Directory.GetCurrentDirectory())
                .AddJsonFile("appsettings.json", optional: false, reloadOnChange: true)
                .AddEnvironmentVariables()
                .Build();

            // Setup dependency injection
            var services = new ServiceCollection();
            ConfigureServices(services, configuration);

            var serviceProvider = services.BuildServiceProvider();

            // Get logger
            var logger = serviceProvider.GetRequiredService<ILogger<Program>>();
            logger.LogInformation("Exchange Graph Reader starting...");

            // Run the application
            await RunApplication(serviceProvider);

            logger.LogInformation("Exchange Graph Reader completed successfully");
            return 0;
        }
        catch (Exception ex)
        {
            Console.ForegroundColor = ConsoleColor.Red;
            Console.WriteLine($"Fatal error: {ex.Message}");
            Console.WriteLine($"Stack trace: {ex.StackTrace}");
            Console.ResetColor();
            return 1;
        }
    }

    private static void ConfigureServices(IServiceCollection services, IConfiguration configuration)
    {
        // Add logging
        services.AddLogging(builder =>
        {
            builder.AddConsole();
            builder.AddConfiguration(configuration.GetSection("Logging"));
        });

        // Bind and register configuration
        var azureAdConfig = new AzureAdConfig();
        configuration.GetSection("AzureAd").Bind(azureAdConfig);
        azureAdConfig.Validate();
        services.AddSingleton(azureAdConfig);

        var graphConfig = new GraphConfig();
        configuration.GetSection("Graph").Bind(graphConfig);
        graphConfig.Validate();
        services.AddSingleton(graphConfig);

        // Register services
        services.AddSingleton<GraphTokenProvider>();
        services.AddSingleton<GraphAuthenticatedClientFactory>();
        services.AddSingleton<GraphMailReader>();
        services.AddSingleton<MessageProcessor>();
    }

    private static async Task RunApplication(ServiceProvider serviceProvider)
    {
        var logger = serviceProvider.GetRequiredService<ILogger<Program>>();
        var mailReader = serviceProvider.GetRequiredService<GraphMailReader>();
        var messageProcessor = serviceProvider.GetRequiredService<MessageProcessor>();
        var config = serviceProvider.GetRequiredService<GraphConfig>();

        // Initialize the mail reader
        mailReader.Initialize();

        Console.WriteLine("╔═══════════════════════════════════════════════════════════════════╗");
        Console.WriteLine("║          Exchange Online Reader - Microsoft Graph API            ║");
        Console.WriteLine("╚═══════════════════════════════════════════════════════════════════╝");
        Console.WriteLine();
        Console.WriteLine($"📧 Mailbox: {config.MailboxEmail}");
        Console.WriteLine();

        while (true)
        {
            Console.WriteLine("Select an option:");
            Console.WriteLine("  1. List all mail folders");
            Console.WriteLine("  2. Read messages from Inbox");
            Console.WriteLine("  3. Read unread messages only");
            Console.WriteLine("  4. Read messages from specific folder");
            Console.WriteLine("  5. Search messages");
            Console.WriteLine("  6. View message details");
            Console.WriteLine("  7. Get all messages with pagination");
            Console.WriteLine("  0. Exit");
            Console.Write("\nEnter your choice: ");

            var choice = Console.ReadLine();

            try
            {
                switch (choice)
                {
                    case "1":
                        await ListFolders(mailReader, messageProcessor);
                        break;

                    case "2":
                        await ReadInboxMessages(mailReader, messageProcessor);
                        break;

                    case "3":
                        await ReadUnreadMessages(mailReader, messageProcessor);
                        break;

                    case "4":
                        await ReadFromFolder(mailReader, messageProcessor);
                        break;

                    case "5":
                        await SearchMessages(mailReader, messageProcessor);
                        break;

                    case "6":
                        await ViewMessageDetails(mailReader, messageProcessor);
                        break;

                    case "7":
                        await GetAllMessagesWithPagination(mailReader, messageProcessor);
                        break;

                    case "0":
                        Console.WriteLine("Exiting...");
                        return;

                    default:
                        Console.WriteLine("Invalid choice. Please try again.");
                        break;
                }
            }
            catch (Exception ex)
            {
                logger.LogError(ex, "Error executing operation");
                Console.ForegroundColor = ConsoleColor.Red;
                Console.WriteLine($"Error: {ex.Message}");
                Console.ResetColor();
            }

            Console.WriteLine("\nPress any key to continue...");
            Console.ReadKey();
            Console.Clear();
        }
    }

    private static async Task ListFolders(GraphMailReader mailReader, MessageProcessor messageProcessor)
    {
        Console.WriteLine("\n📁 Retrieving mail folders...\n");
        var folders = await mailReader.GetMailFoldersAsync();
        messageProcessor.DisplayFolders(folders);
    }

    private static async Task ReadInboxMessages(GraphMailReader mailReader, MessageProcessor messageProcessor)
    {
        Console.Write("\nEnter number of messages to retrieve (default 50): ");
        var input = Console.ReadLine();
        int? count = string.IsNullOrWhiteSpace(input) ? null : int.Parse(input);

        Console.WriteLine("\n📬 Retrieving inbox messages...\n");
        var messages = await mailReader.GetInboxMessagesAsync(count);

        if (messages.Count > 0)
        {
            messageProcessor.DisplayMessageList(messages);

            Console.Write("View details? Enter message number (or press Enter to skip): ");
            var selection = Console.ReadLine();
            
            if (!string.IsNullOrWhiteSpace(selection) && int.TryParse(selection, out int index) && index > 0 && index <= messages.Count)
            {
                var selectedMessage = await mailReader.GetMessageDetailsAsync(messages[index - 1].Id!);
                if (selectedMessage != null)
                {
                    messageProcessor.DisplayMessageDetails(selectedMessage);

                    if (selectedMessage.HasAttachments == true)
                    {
                        Console.Write("\nShow attachments? (y/n): ");
                        if (Console.ReadLine()?.ToLower() == "y")
                        {
                            var attachments = await mailReader.GetAttachmentsAsync(selectedMessage.Id!);
                            messageProcessor.DisplayAttachments(attachments);
                        }
                    }
                }
            }
        }
        else
        {
            Console.WriteLine("No messages found.");
        }
    }

    private static async Task ReadUnreadMessages(GraphMailReader mailReader, MessageProcessor messageProcessor)
    {
        Console.WriteLine("\n📬 Retrieving unread messages...\n");
        var messages = await mailReader.GetInboxMessagesAsync(unreadOnly: true);
        
        if (messages.Count > 0)
        {
            messageProcessor.DisplayMessageList(messages);
            
            foreach (var message in messages)
            {
                messageProcessor.DisplayMessageSummary(message);
            }
        }
        else
        {
            Console.WriteLine("No unread messages found.");
        }
    }

    private static async Task ReadFromFolder(GraphMailReader mailReader, MessageProcessor messageProcessor)
    {
        Console.Write("\nEnter folder name: ");
        var folderName = Console.ReadLine();

        if (string.IsNullOrWhiteSpace(folderName))
        {
            Console.WriteLine("Folder name cannot be empty.");
            return;
        }

        Console.WriteLine($"\n📬 Retrieving messages from '{folderName}'...\n");
        var messages = await mailReader.GetMessagesAsync(folderName);

        if (messages.Count > 0)
        {
            messageProcessor.DisplayMessageList(messages);
            
            foreach (var message in messages)
            {
                messageProcessor.DisplayMessageSummary(message);
            }
        }
        else
        {
            Console.WriteLine($"No messages found in folder '{folderName}'.");
        }
    }

    private static async Task SearchMessages(GraphMailReader mailReader, MessageProcessor messageProcessor)
    {
        Console.WriteLine("\nSearch examples:");
        Console.WriteLine("  - \"subject:report\" - Search in subject");
        Console.WriteLine("  - \"from:john@example.com\" - Search by sender");
        Console.WriteLine("  - \"important\" - Search anywhere");
        Console.Write("\nEnter search query: ");
        
        var query = Console.ReadLine();

        if (string.IsNullOrWhiteSpace(query))
        {
            Console.WriteLine("Search query cannot be empty.");
            return;
        }

        Console.WriteLine($"\n🔍 Searching for: {query}...\n");
        var messages = await mailReader.SearchMessagesAsync(query);

        if (messages.Count > 0)
        {
            messageProcessor.DisplayMessageList(messages);
            
            foreach (var message in messages)
            {
                messageProcessor.DisplayMessageSummary(message);
            }
        }
        else
        {
            Console.WriteLine("No messages found matching the search query.");
        }
    }

    private static async Task ViewMessageDetails(GraphMailReader mailReader, MessageProcessor messageProcessor)
    {
        Console.Write("\nEnter Message ID: ");
        var messageId = Console.ReadLine();

        if (string.IsNullOrWhiteSpace(messageId))
        {
            Console.WriteLine("Message ID cannot be empty.");
            return;
        }

        Console.WriteLine("\n📧 Retrieving message details...\n");
        var message = await mailReader.GetMessageDetailsAsync(messageId);

        if (message != null)
        {
            messageProcessor.DisplayMessageDetails(message);

            if (message.HasAttachments == true)
            {
                Console.Write("\nShow attachments? (y/n): ");
                if (Console.ReadLine()?.ToLower() == "y")
                {
                    var attachments = await mailReader.GetAttachmentsAsync(messageId);
                    messageProcessor.DisplayAttachments(attachments);
                }
            }

            Console.Write("\nMark as read? (y/n): ");
            if (Console.ReadLine()?.ToLower() == "y")
            {
                await mailReader.MarkAsReadAsync(messageId);
                Console.WriteLine("✓ Message marked as read.");
            }
        }
        else
        {
            Console.WriteLine("Message not found.");
        }
    }

    private static async Task GetAllMessagesWithPagination(GraphMailReader mailReader, MessageProcessor messageProcessor)
    {
        Console.Write("\nEnter folder name (default: Inbox): ");
        var folderName = Console.ReadLine();
        if (string.IsNullOrWhiteSpace(folderName))
            folderName = "Inbox";

        Console.Write("Enter max pages to retrieve (default: 10): ");
        var pagesInput = Console.ReadLine();
        int maxPages = string.IsNullOrWhiteSpace(pagesInput) ? 10 : int.Parse(pagesInput);

        Console.WriteLine($"\n📬 Retrieving all messages from '{folderName}' with pagination...\n");
        var messages = await mailReader.GetAllMessagesAsync(folderName, maxPages);

        if (messages.Count > 0)
        {
            Console.WriteLine($"Retrieved {messages.Count} total messages.");
            messageProcessor.DisplayMessageList(messages);
        }
        else
        {
            Console.WriteLine("No messages found.");
        }
    }
}
