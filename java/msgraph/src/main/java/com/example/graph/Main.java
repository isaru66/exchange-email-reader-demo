package com.example.graph;

import com.example.graph.auth.GraphClientProvider;
import com.example.graph.config.GraphConfig;
import com.example.graph.mail.AttachmentHandler;
import com.example.graph.mail.GraphMailService;
import com.example.graph.mail.MessageReader;
import com.microsoft.graph.models.Attachment;
import com.microsoft.graph.models.MailFolder;
import com.microsoft.graph.models.Message;
import com.microsoft.graph.models.Recipient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Main demo application for Microsoft Graph API email access.
 * Demonstrates Phase 1-3 functionality: Authentication, Client Setup, and Email Reading.
 */
public class Main {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);
    
    // User to access - should be set via environment variable or passed as argument
    private static final String DEFAULT_USER = System.getenv("GRAPH_USER_EMAIL");

    public static void main(String[] args) {
        logger.info("Starting Microsoft Graph Email Demo");

        try {
            // Determine which user mailbox to access
            String userPrincipalName = getUserPrincipalName(args);
            logger.info("Accessing mailbox for user: {}", userPrincipalName);

            // Phase 1: Configuration and Authentication
            logger.info("=== Phase 1: Authentication Setup ===");
            GraphConfig config = new GraphConfig();
            logger.info("Configuration loaded successfully");
            logger.info("Client ID: {}", maskSensitiveData(config.getClientId()));
            logger.info("Tenant ID: {}", config.getTenantId());

            // Phase 2: Initialize Graph Client
            logger.info("\n=== Phase 2: Graph Client Initialization ===");
            GraphClientProvider clientProvider = GraphClientProvider.getInstance(config);
            logger.info("Graph client initialized successfully");

            // Create service instances
            GraphMailService mailService = new GraphMailService(clientProvider);
            MessageReader messageReader = new MessageReader(clientProvider);
            AttachmentHandler attachmentHandler = new AttachmentHandler(clientProvider);

            // Phase 3: Email Reading Operations
            logger.info("\n=== Phase 3: Email Reading Operations ===");

            // 3.1: List inbox messages
            demonstrateListInbox(mailService, userPrincipalName);

            // 3.2: List mail folders
            demonstrateListFolders(mailService, userPrincipalName);

            // 3.3: Filter messages by read status
            demonstrateFilterByReadStatus(messageReader, userPrincipalName);

            // 3.4: Search messages
            demonstrateSearchMessages(messageReader, userPrincipalName);

            // 3.5: Get message details with attachments
            demonstrateMessageDetails(mailService, messageReader, attachmentHandler, userPrincipalName);

            logger.info("\n=== Demo completed successfully ===");
        } catch (IllegalStateException e) {
            logger.error("Configuration error: {}", e.getMessage());
            logger.error("Please ensure environment variables are set:");
            logger.error("  - AZURE_CLIENT_ID");
            logger.error("  - AZURE_TENANT_ID");
            logger.error("  - AZURE_CLIENT_SECRET");
            logger.error("  - GRAPH_USER_EMAIL (optional, or pass as argument)");
            System.exit(1);
        } catch (Exception e) {
            logger.error("Error during execution", e);
            System.exit(1);
        }
    }

    /**
     * Demonstrates listing inbox messages.
     */
    private static void demonstrateListInbox(GraphMailService mailService, String userPrincipalName) {
        try {
            logger.info("\n--- Listing Inbox Messages ---");
            List<Message> messages = mailService.listInboxMessages(userPrincipalName, 10);
            
            if (messages.isEmpty()) {
                logger.info("No messages found in inbox");
            } else {
                logger.info("Found {} messages in inbox:", messages.size());
                for (int i = 0; i < messages.size(); i++) {
                    Message msg = messages.get(i);
                    logger.info("  [{}] Subject: {}", i + 1, msg.getSubject());
                    logger.info("      From: {}", getEmailAddress(msg.getFrom()));
                    logger.info("      Received: {}", formatDateTime(msg.getReceivedDateTime()));
                    logger.info("      Read: {}, Attachments: {}", msg.getIsRead(), msg.getHasAttachments());
                }
            }
        } catch (Exception e) {
            logger.error("Failed to list inbox messages", e);
        }
    }

    /**
     * Demonstrates listing mail folders.
     */
    private static void demonstrateListFolders(GraphMailService mailService, String userPrincipalName) {
        try {
            logger.info("\n--- Listing Mail Folders ---");
            List<MailFolder> folders = mailService.listMailFolders(userPrincipalName);
            
            if (folders.isEmpty()) {
                logger.info("No folders found");
            } else {
                logger.info("Found {} mail folders:", folders.size());
                for (MailFolder folder : folders) {
                    logger.info("  - {} (ID: {}, Unread: {}, Total: {})", 
                               folder.getDisplayName(), 
                               folder.getId(),
                               folder.getUnreadItemCount(),
                               folder.getTotalItemCount());
                }
            }
        } catch (Exception e) {
            logger.error("Failed to list mail folders", e);
        }
    }

    /**
     * Demonstrates filtering messages by read status.
     */
    private static void demonstrateFilterByReadStatus(MessageReader messageReader, String userPrincipalName) {
        try {
            logger.info("\n--- Filtering Unread Messages ---");
            List<Message> unreadMessages = messageReader.filterByReadStatus(userPrincipalName, false, 5);
            
            if (unreadMessages.isEmpty()) {
                logger.info("No unread messages found");
            } else {
                logger.info("Found {} unread messages:", unreadMessages.size());
                for (Message msg : unreadMessages) {
                    logger.info("  - {}", msg.getSubject());
                    logger.info("    From: {}", getEmailAddress(msg.getFrom()));
                }
            }
        } catch (Exception e) {
            logger.error("Failed to filter messages by read status", e);
        }
    }

    /**
     * Demonstrates searching messages.
     */
    private static void demonstrateSearchMessages(MessageReader messageReader, String userPrincipalName) {
        try {
            logger.info("\n--- Searching Messages ---");
            // You can customize the search query
            String searchQuery = "meeting";
            List<Message> searchResults = messageReader.searchMessages(userPrincipalName, searchQuery, 5);
            
            if (searchResults.isEmpty()) {
                logger.info("No messages found matching '{}'", searchQuery);
            } else {
                logger.info("Found {} messages matching '{}':", searchResults.size(), searchQuery);
                for (Message msg : searchResults) {
                    logger.info("  - {}", msg.getSubject());
                    logger.info("    Preview: {}", 
                               msg.getBodyPreview() != null && msg.getBodyPreview().length() > 100 
                                   ? msg.getBodyPreview().substring(0, 100) + "..." 
                                   : msg.getBodyPreview());
                }
            }
        } catch (Exception e) {
            logger.error("Failed to search messages", e);
        }
    }

    /**
     * Demonstrates getting message details and handling attachments.
     */
    private static void demonstrateMessageDetails(GraphMailService mailService, 
                                                  MessageReader messageReader,
                                                  AttachmentHandler attachmentHandler,
                                                  String userPrincipalName) {
        try {
            logger.info("\n--- Getting Message Details ---");
            // Get first message from inbox
            List<Message> messages = mailService.listInboxMessages(userPrincipalName, 1);
            
            if (messages.isEmpty()) {
                logger.info("No messages available to demonstrate details");
                return;
            }

            Message firstMessage = messages.get(0);
            String messageId = firstMessage.getId();
            
            // Get full message details
            Message detailedMessage = messageReader.getMessageDetails(userPrincipalName, messageId);
            
            logger.info("Message Details:");
            logger.info("  Subject: {}", detailedMessage.getSubject());
            logger.info("  From: {}", getEmailAddress(detailedMessage.getFrom()));
            logger.info("  To: {}", getRecipients(detailedMessage.getToRecipients()));
            logger.info("  Received: {}", formatDateTime(detailedMessage.getReceivedDateTime()));
            logger.info("  Importance: {}", detailedMessage.getImportance());
            logger.info("  Has Attachments: {}", detailedMessage.getHasAttachments());
            
            if (detailedMessage.getBody() != null) {
                String bodyContent = detailedMessage.getBody().getContent();
                logger.info("  Body Type: {}", detailedMessage.getBody().getContentType());
                logger.info("  Body Preview: {}", 
                           bodyContent != null && bodyContent.length() > 200 
                               ? bodyContent.substring(0, 200) + "..." 
                               : bodyContent);
            }

            // List attachments if present
            if (Boolean.TRUE.equals(detailedMessage.getHasAttachments())) {
                logger.info("\n--- Listing Attachments ---");
                List<Attachment> attachments = attachmentHandler.listAttachments(userPrincipalName, messageId);
                logger.info("Found {} attachments:", attachments.size());
                for (Attachment attachment : attachments) {
                    logger.info("  - Name: {}", attachment.getName());
                    logger.info("    Size: {} bytes", attachment.getSize());
                    logger.info("    Type: {}", attachment.getOdataType());
                }
            }
        } catch (Exception e) {
            logger.error("Failed to get message details", e);
        }
    }

    /**
     * Gets the user principal name from arguments or environment variable.
     */
    private static String getUserPrincipalName(String[] args) {
        if (args.length > 0 && args[0] != null && !args[0].trim().isEmpty()) {
            return args[0];
        }
        
        if (DEFAULT_USER != null && !DEFAULT_USER.trim().isEmpty()) {
            return DEFAULT_USER;
        }

        throw new IllegalStateException(
            "User email not specified. Please set GRAPH_USER_EMAIL environment variable or pass as argument."
        );
    }

    /**
     * Extracts email address from a Recipient object.
     */
    private static String getEmailAddress(Recipient recipient) {
        if (recipient == null || recipient.getEmailAddress() == null) {
            return "Unknown";
        }
        return recipient.getEmailAddress().getAddress();
    }

    /**
     * Formats a list of recipients as a comma-separated string.
     */
    private static String getRecipients(List<Recipient> recipients) {
        if (recipients == null || recipients.isEmpty()) {
            return "None";
        }
        
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < recipients.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(getEmailAddress(recipients.get(i)));
        }
        return sb.toString();
    }

    /**
     * Formats an OffsetDateTime for display.
     */
    private static String formatDateTime(OffsetDateTime dateTime) {
        if (dateTime == null) {
            return "Unknown";
        }
        
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            .withZone(ZoneId.systemDefault());
        
        return dateTime.format(formatter);
    }

    /**
     * Masks sensitive data for logging.
     */
    private static String maskSensitiveData(String data) {
        if (data == null || data.length() <= 8) {
            return "****";
        }
        return data.substring(0, 4) + "****" + data.substring(data.length() - 4);
    }
}
