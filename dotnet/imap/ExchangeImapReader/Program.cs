using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.Logging;
using ExchangeImapReader.Config;
using ExchangeImapReader.Auth;
using ExchangeImapReader.Mail;

namespace ExchangeImapReader;

class Program
{
    static async Task<int> Main(string[] args)
    {
        try
        {
            Console.WriteLine("Exchange Online IMAP Reader with OAuth2");
            Console.WriteLine(new string('=', 80));
            Console.WriteLine();

            // Build configuration
            var configuration = new ConfigurationBuilder()
                .SetBasePath(Directory.GetCurrentDirectory())
                .AddJsonFile("appsettings.json", optional: false, reloadOnChange: true)
                .AddEnvironmentVariables()
                .AddCommandLine(args)
                .Build();

            // Setup dependency injection
            var serviceProvider = ConfigureServices(configuration);

            // Run the application
            var app = serviceProvider.GetRequiredService<Application>();
            await app.RunAsync();

            Console.WriteLine();
            Console.WriteLine("Application completed successfully.");
            return 0;
        }
        catch (Exception ex)
        {
            Console.ForegroundColor = ConsoleColor.Red;
            Console.WriteLine($"Fatal error: {ex.Message}");
            Console.ResetColor();
            Console.WriteLine();
            Console.WriteLine("Stack trace:");
            Console.WriteLine(ex.StackTrace);
            return 1;
        }
    }

    private static ServiceProvider ConfigureServices(IConfiguration configuration)
    {
        var services = new ServiceCollection();

        // Add logging
        services.AddLogging(builder =>
        {
            builder.AddConfiguration(configuration.GetSection("Logging"));
            builder.AddConsole();
        });

        // Bind configuration sections
        var azureAdConfig = new AzureAdConfig();
        configuration.GetSection("AzureAd").Bind(azureAdConfig);
        services.AddSingleton(azureAdConfig);

        var imapConfig = new ImapConfig();
        configuration.GetSection("Imap").Bind(imapConfig);
        services.AddSingleton(imapConfig);

        // Register services
        services.AddSingleton<OAuth2TokenProvider>();
        services.AddSingleton<ImapOAuth2Authenticator>();
        services.AddTransient<ImapMailReader>();
        services.AddTransient<MessageProcessor>();
        services.AddTransient<Application>();

        return services.BuildServiceProvider();
    }
}

/// <summary>
/// Main application logic
/// </summary>
class Application
{
    private readonly ImapMailReader _mailReader;
    private readonly MessageProcessor _messageProcessor;
    private readonly ILogger<Application> _logger;

    public Application(
        ImapMailReader mailReader,
        MessageProcessor messageProcessor,
        ILogger<Application> logger)
    {
        _mailReader = mailReader ?? throw new ArgumentNullException(nameof(mailReader));
        _messageProcessor = messageProcessor ?? throw new ArgumentNullException(nameof(messageProcessor));
        _logger = logger ?? throw new ArgumentNullException(nameof(logger));
    }

    public async Task RunAsync()
    {
        try
        {
            _logger.LogInformation("Starting Exchange Online IMAP reader application");

            // Connect to IMAP server
            Console.WriteLine("Connecting to Exchange Online IMAP server...");
            await _mailReader.ConnectAsync();
            Console.WriteLine("✓ Connected successfully");
            Console.WriteLine();

            // Authenticate with OAuth2
            Console.WriteLine("Authenticating with OAuth2 (Service Principal)...");
            await _mailReader.AuthenticateAsync();
            Console.WriteLine("✓ Authenticated successfully");
            Console.WriteLine();

            // List folders
            Console.WriteLine("Retrieving mailbox folders...");
            var folders = await _mailReader.GetFoldersAsync();
            Console.WriteLine($"✓ Found {folders.Count} folders:");
            foreach (var folder in folders)
            {
                Console.WriteLine($"  - {folder.FullName}");
            }
            Console.WriteLine();

            // Read messages from Inbox
            Console.WriteLine("Reading messages from Inbox...");
            var messages = await _mailReader.ReadInboxAsync(maxMessages: 10);
            Console.WriteLine($"✓ Retrieved {messages.Count} messages");
            Console.WriteLine();

            if (messages.Count > 0)
            {
                // Display summary
                _messageProcessor.DisplayMessagesSummary(messages);
                Console.WriteLine();

                // Ask user if they want to see detailed view
                Console.Write("Do you want to view detailed message information? (y/n): ");
                var response = Console.ReadLine()?.Trim().ToLower();

                if (response == "y" || response == "yes")
                {
                    for (int i = 0; i < messages.Count; i++)
                    {
                        _messageProcessor.ProcessMessage(messages[i], i + 1);

                        if (i < messages.Count - 1)
                        {
                            Console.WriteLine();
                            Console.Write("Press any key to continue to next message (or 'q' to quit)...");
                            var key = Console.ReadKey();
                            Console.WriteLine();

                            if (key.KeyChar == 'q' || key.KeyChar == 'Q')
                                break;
                        }
                    }
                }

                // Ask about saving attachments
                var totalAttachments = messages.Sum(m => m.Attachments.Count());
                if (totalAttachments > 0)
                {
                    Console.WriteLine();
                    Console.WriteLine($"Total attachments across all messages: {totalAttachments}");
                    Console.Write("Do you want to save all attachments? (y/n): ");
                    response = Console.ReadLine()?.Trim().ToLower();

                    if (response == "y" || response == "yes")
                    {
                        var attachmentsDir = Path.Combine(Directory.GetCurrentDirectory(), "Attachments");
                        Console.WriteLine($"Saving attachments to: {attachmentsDir}");

                        for (int i = 0; i < messages.Count; i++)
                        {
                            if (messages[i].Attachments.Any())
                            {
                                var messageDir = Path.Combine(attachmentsDir, $"Message_{i + 1}");
                                await _messageProcessor.SaveAttachmentsAsync(messages[i], messageDir);
                            }
                        }

                        Console.WriteLine("✓ All attachments saved");
                    }
                }
            }
            else
            {
                Console.WriteLine("No messages found in Inbox");
            }

            // Disconnect
            Console.WriteLine();
            Console.WriteLine("Disconnecting from IMAP server...");
            await _mailReader.DisconnectAsync();
            Console.WriteLine("✓ Disconnected successfully");

            _logger.LogInformation("Application completed successfully");
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "Application error");
            throw;
        }
    }
}
