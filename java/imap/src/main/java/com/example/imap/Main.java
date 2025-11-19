package com.example.imap;

import com.example.imap.auth.OAuth2TokenProvider;
import com.example.imap.config.AzureAdConfig;
import com.example.imap.mail.ImapMailReader;
import com.example.imap.mail.MailboxManager;
import com.example.imap.mail.MessageProcessor;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Main application demonstrating IMAP access to Microsoft Exchange/Outlook
 * using OAuth2 authentication with Client Credentials flow.
 * 
 * Prerequisites:
 * 1. Azure AD app registration with IMAP.AccessAsApp permission
 * 2. Admin consent granted for the application permission
 * 3. Mailbox access granted via Exchange PowerShell
 * 4. Environment variables set:
 *    - AZURE_CLIENT_ID
 *    - AZURE_TENANT_ID
 *    - AZURE_CLIENT_SECRET
 *    - TARGET_MAILBOX
 */
public class Main {
    
    private static final Logger logger = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        logger.info("Starting IMAP OAuth2 Demo Application");
        
        try {
            // Step 1: Load configuration from environment variables
            logger.info("Loading configuration from environment variables");
            AzureAdConfig config = AzureAdConfig.fromEnvironment();
            logger.info("Configuration loaded for mailbox: {}", config.getTargetMailbox());
            
            // Step 2: Initialize OAuth2 token provider
            logger.info("Initializing OAuth2 token provider");
            OAuth2TokenProvider tokenProvider = new OAuth2TokenProvider(config);
            
            // Step 3: Create IMAP mail reader
            logger.info("Creating IMAP mail reader");
            ImapMailReader mailReader = new ImapMailReader(tokenProvider);
            
            // Step 4: Connect to IMAP server
            logger.info("Connecting to IMAP server");
            mailReader.connect();
            logger.info("Successfully connected to IMAP server");
            
            // Step 5: Create mailbox manager
            MailboxManager mailboxManager = new MailboxManager(mailReader.getStore());
            
            // Step 6: List all folders
            logger.info("Listing all folders");
            List<String> folders = mailboxManager.listFolders();
            System.out.println("\n" + "=".repeat(80));
            System.out.println("Available Folders:");
            System.out.println("=".repeat(80));
            for (String folder : folders) {
                System.out.println("  - " + folder);
            }
            
            // Step 7: Open INBOX and display information
            logger.info("Opening INBOX folder");
            Folder inbox = mailboxManager.openInbox(true); // Read-only mode
            
            System.out.println("\n" + "=".repeat(80));
            System.out.println("INBOX Information:");
            System.out.println("=".repeat(80));
            System.out.println("Total Messages: " + inbox.getMessageCount());
            System.out.println("New Messages: " + inbox.getNewMessageCount());
            System.out.println("Unread Messages: " + inbox.getUnreadMessageCount());
            
            // Step 8: Retrieve and display latest 5 messages
            int messagesToRetrieve = 5;
            logger.info("Retrieving latest {} messages", messagesToRetrieve);
            Message[] messages = mailboxManager.getLatestMessages(inbox, messagesToRetrieve);
            
            System.out.println("\n" + "=".repeat(80));
            System.out.println("Latest " + messages.length + " Messages:");
            System.out.println("=".repeat(80) + "\n");
            
            // Step 9: Process and display each message
            MessageProcessor processor = new MessageProcessor();
            
            for (int i = 0; i < messages.length; i++) {
                logger.info("Processing message {}/{}", i + 1, messages.length);
                
                try {
                    MessageProcessor.EmailMessage email = processor.processMessage(messages[i]);
                    processor.printMessage(email);
                    
                } catch (MessagingException e) {
                    logger.error("Error processing message {}", i + 1, e);
                    System.err.println("Error processing message " + (i + 1) + ": " + e.getMessage());
                }
            }
            
            // Step 10: Clean up
            logger.info("Closing folder and disconnecting");
            mailboxManager.closeFolder(inbox, false);
            mailReader.disconnect();
            
            logger.info("Application completed successfully");
            System.out.println("\n" + "=".repeat(80));
            System.out.println("Application completed successfully");
            System.out.println("=".repeat(80));
            
        } catch (IllegalStateException e) {
            logger.error("Configuration error: {}", e.getMessage());
            System.err.println("\nConfiguration Error: " + e.getMessage());
            System.err.println("\nPlease ensure the following environment variables are set:");
            System.err.println("  - AZURE_CLIENT_ID");
            System.err.println("  - AZURE_TENANT_ID");
            System.err.println("  - AZURE_CLIENT_SECRET");
            System.err.println("  - TARGET_MAILBOX");
            System.exit(1);
            
        } catch (MessagingException e) {
            logger.error("Messaging error: {}", e.getMessage(), e);
            System.err.println("\nMessaging Error: " + e.getMessage());
            System.err.println("\nPlease verify:");
            System.err.println("  - IMAP is enabled for the mailbox");
            System.err.println("  - Application has IMAP.AccessAsApp permission with admin consent");
            System.err.println("  - Service principal has been granted mailbox access");
            System.err.println("  - Network allows IMAP connection (port 993)");
            System.exit(1);
            
        } catch (Exception e) {
            logger.error("Unexpected error: {}", e.getMessage(), e);
            System.err.println("\nUnexpected Error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
