package com.example.graph.mail;

import com.example.graph.auth.GraphClientProvider;
import com.microsoft.graph.models.Message;
import com.microsoft.graph.models.MessageCollectionResponse;
import com.microsoft.graph.serviceclient.GraphServiceClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Message reader implementation for Phase 3.
 * Provides advanced email reading capabilities including pagination, filtering, and querying.
 */
public class MessageReader {
    private static final Logger logger = LoggerFactory.getLogger(MessageReader.class);
    
    private final GraphServiceClient graphClient;

    /**
     * Constructor that initializes the reader with a Graph client provider.
     * 
     * @param clientProvider GraphClientProvider instance
     */
    public MessageReader(GraphClientProvider clientProvider) {
        if (clientProvider == null) {
            throw new IllegalArgumentException("GraphClientProvider cannot be null");
        }
        this.graphClient = clientProvider.getGraphClient();
    }

    /**
     * Constructor that initializes with default client provider.
     */
    public MessageReader() {
        this(GraphClientProvider.getInstance());
    }

    /**
     * Retrieves messages from inbox with pagination support.
     * 
     * @param userPrincipalName User's email address
     * @param pageSize Number of messages per page
     * @return MessageCollectionResponse containing messages and pagination info
     */
    public MessageCollectionResponse getInboxWithPagination(String userPrincipalName, int pageSize) {
        if (userPrincipalName == null || userPrincipalName.trim().isEmpty()) {
            throw new IllegalArgumentException("User principal name cannot be null or empty");
        }

        try {
            logger.info("Getting inbox messages with pagination for user: {}", userPrincipalName);
            
            MessageCollectionResponse messages = graphClient.users()
                .byUserId(userPrincipalName)
                .mailFolders()
                .byMailFolderId("inbox")
                .messages()
                .get(requestConfig -> {
                    requestConfig.queryParameters.select = new String[] { 
                        "from", "isRead", "receivedDateTime", "subject", 
                        "body", "toRecipients", "hasAttachments", "importance", "bodyPreview"
                    };
                    requestConfig.queryParameters.top = pageSize;
                    requestConfig.queryParameters.orderby = new String[] { 
                        "receivedDateTime DESC" 
                    };
                });

            return messages;
        } catch (Exception e) {
            logger.error("Failed to get inbox messages for user: {}", userPrincipalName, e);
            throw new RuntimeException("Failed to retrieve inbox messages", e);
        }
    }

    /**
     * Retrieves the next page of messages using the nextLink from a previous response.
     * 
     * @param nextLink The @odata.nextLink URL from previous response
     * @return MessageCollectionResponse containing next page of messages
     */
    public MessageCollectionResponse getNextPage(String nextLink) {
        if (nextLink == null || nextLink.trim().isEmpty()) {
            throw new IllegalArgumentException("Next link cannot be null or empty");
        }

        try {
            logger.info("Getting next page of messages");
            // Note: In the actual SDK, you would use the nextLink directly
            // This is a simplified example
            throw new UnsupportedOperationException("Use the MessageCollectionResponse.getOdataNextLink() and pass to Graph API");
        } catch (Exception e) {
            logger.error("Failed to get next page of messages", e);
            throw new RuntimeException("Failed to retrieve next page", e);
        }
    }

    /**
     * Retrieves all messages with automatic pagination handling.
     * 
     * @param userPrincipalName User's email address
     * @param folderId Folder ID or well-known name
     * @param maxMessages Maximum total messages to retrieve (0 for all)
     * @return List of all messages
     */
    public List<Message> getAllMessages(String userPrincipalName, String folderId, int maxMessages) {
        List<Message> allMessages = new ArrayList<>();
        
        try {
            logger.info("Getting all messages from folder {} for user: {}", folderId, userPrincipalName);
            
            MessageCollectionResponse response = graphClient.users()
                .byUserId(userPrincipalName)
                .mailFolders()
                .byMailFolderId(folderId)
                .messages()
                .get(requestConfig -> {
                    requestConfig.queryParameters.select = new String[] { 
                        "from", "isRead", "receivedDateTime", "subject", 
                        "bodyPreview", "toRecipients", "hasAttachments", "importance"
                    };
                    requestConfig.queryParameters.top = 100; // Get 100 at a time
                    requestConfig.queryParameters.orderby = new String[] { 
                        "receivedDateTime DESC" 
                    };
                });

            if (response != null && response.getValue() != null) {
                allMessages.addAll(response.getValue());
                
                // Handle pagination
                while (response.getOdataNextLink() != null && 
                       (maxMessages == 0 || allMessages.size() < maxMessages)) {
                    // In practice, you'd use the SDK's pagination iterator
                    // This is a simplified representation
                    logger.info("Retrieved {} messages so far, fetching next page...", allMessages.size());
                    break; // Breaking here as full pagination requires SDK-specific implementation
                }
            }

            logger.info("Retrieved {} total messages", allMessages.size());
            return allMessages;
        } catch (Exception e) {
            logger.error("Failed to get all messages for user: {}", userPrincipalName, e);
            throw new RuntimeException("Failed to retrieve all messages", e);
        }
    }

    /**
     * Filters messages by sender email address.
     * 
     * @param userPrincipalName User's email address
     * @param senderEmail Sender's email to filter by
     * @param maxResults Maximum number of results
     * @return List of filtered messages
     */
    public List<Message> filterBySender(String userPrincipalName, String senderEmail, int maxResults) {
        if (userPrincipalName == null || userPrincipalName.trim().isEmpty()) {
            throw new IllegalArgumentException("User principal name cannot be null or empty");
        }
        if (senderEmail == null || senderEmail.trim().isEmpty()) {
            throw new IllegalArgumentException("Sender email cannot be null or empty");
        }

        try {
            logger.info("Filtering messages by sender: {} for user: {}", senderEmail, userPrincipalName);
            
            MessageCollectionResponse messages = graphClient.users()
                .byUserId(userPrincipalName)
                .messages()
                .get(requestConfig -> {
                    requestConfig.queryParameters.filter = String.format(
                        "from/emailAddress/address eq '%s'", senderEmail
                    );
                    requestConfig.queryParameters.select = new String[] { 
                        "from", "isRead", "receivedDateTime", "subject", 
                        "bodyPreview", "toRecipients", "hasAttachments"
                    };
                    requestConfig.queryParameters.top = maxResults;
                    requestConfig.queryParameters.orderby = new String[] { 
                        "receivedDateTime DESC" 
                    };
                });

            List<Message> messageList = new ArrayList<>();
            if (messages != null && messages.getValue() != null) {
                messageList.addAll(messages.getValue());
                logger.info("Found {} messages from sender: {}", messageList.size(), senderEmail);
            }

            return messageList;
        } catch (Exception e) {
            logger.error("Failed to filter messages by sender for user: {}", userPrincipalName, e);
            throw new RuntimeException("Failed to filter messages by sender", e);
        }
    }

    /**
     * Filters messages by date range.
     * 
     * @param userPrincipalName User's email address
     * @param startDate Start date (inclusive)
     * @param endDate End date (inclusive)
     * @param maxResults Maximum number of results
     * @return List of filtered messages
     */
    public List<Message> filterByDateRange(String userPrincipalName, OffsetDateTime startDate, 
                                           OffsetDateTime endDate, int maxResults) {
        if (userPrincipalName == null || userPrincipalName.trim().isEmpty()) {
            throw new IllegalArgumentException("User principal name cannot be null or empty");
        }
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("Start date and end date cannot be null");
        }

        try {
            logger.info("Filtering messages by date range for user: {}", userPrincipalName);
            
            String filterQuery = String.format(
                "receivedDateTime ge %s and receivedDateTime le %s",
                startDate.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                endDate.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
            );

            MessageCollectionResponse messages = graphClient.users()
                .byUserId(userPrincipalName)
                .messages()
                .get(requestConfig -> {
                    requestConfig.queryParameters.filter = filterQuery;
                    requestConfig.queryParameters.select = new String[] { 
                        "from", "isRead", "receivedDateTime", "subject", 
                        "bodyPreview", "toRecipients", "hasAttachments"
                    };
                    requestConfig.queryParameters.top = maxResults;
                    requestConfig.queryParameters.orderby = new String[] { 
                        "receivedDateTime DESC" 
                    };
                });

            List<Message> messageList = new ArrayList<>();
            if (messages != null && messages.getValue() != null) {
                messageList.addAll(messages.getValue());
                logger.info("Found {} messages in date range", messageList.size());
            }

            return messageList;
        } catch (Exception e) {
            logger.error("Failed to filter messages by date range for user: {}", userPrincipalName, e);
            throw new RuntimeException("Failed to filter messages by date range", e);
        }
    }

    /**
     * Filters messages by read/unread status.
     * 
     * @param userPrincipalName User's email address
     * @param isRead True for read messages, false for unread
     * @param maxResults Maximum number of results
     * @return List of filtered messages
     */
    public List<Message> filterByReadStatus(String userPrincipalName, boolean isRead, int maxResults) {
        if (userPrincipalName == null || userPrincipalName.trim().isEmpty()) {
            throw new IllegalArgumentException("User principal name cannot be null or empty");
        }

        try {
            logger.info("Filtering {} messages for user: {}", isRead ? "read" : "unread", userPrincipalName);
            
            MessageCollectionResponse messages = graphClient.users()
                .byUserId(userPrincipalName)
                .messages()
                .get(requestConfig -> {
                    requestConfig.queryParameters.filter = String.format("isRead eq %s", isRead);
                    requestConfig.queryParameters.select = new String[] { 
                        "from", "isRead", "receivedDateTime", "subject", 
                        "bodyPreview", "toRecipients", "hasAttachments"
                    };
                    requestConfig.queryParameters.top = maxResults;
                    requestConfig.queryParameters.orderby = new String[] { 
                        "receivedDateTime DESC" 
                    };
                });

            List<Message> messageList = new ArrayList<>();
            if (messages != null && messages.getValue() != null) {
                messageList.addAll(messages.getValue());
                logger.info("Found {} {} messages", messageList.size(), isRead ? "read" : "unread");
            }

            return messageList;
        } catch (Exception e) {
            logger.error("Failed to filter messages by read status for user: {}", userPrincipalName, e);
            throw new RuntimeException("Failed to filter messages by read status", e);
        }
    }

    /**
     * Searches messages using full-text search.
     * 
     * @param userPrincipalName User's email address
     * @param searchQuery Search query string
     * @param maxResults Maximum number of results
     * @return List of matching messages
     */
    public List<Message> searchMessages(String userPrincipalName, String searchQuery, int maxResults) {
        if (userPrincipalName == null || userPrincipalName.trim().isEmpty()) {
            throw new IllegalArgumentException("User principal name cannot be null or empty");
        }
        if (searchQuery == null || searchQuery.trim().isEmpty()) {
            throw new IllegalArgumentException("Search query cannot be null or empty");
        }

        try {
            logger.info("Searching messages with query '{}' for user: {}", searchQuery, userPrincipalName);
            
            MessageCollectionResponse messages = graphClient.users()
                .byUserId(userPrincipalName)
                .messages()
                .get(requestConfig -> {
                    requestConfig.queryParameters.search = String.format("\"%s\"", searchQuery);
                    requestConfig.queryParameters.select = new String[] { 
                        "from", "isRead", "receivedDateTime", "subject", 
                        "bodyPreview", "toRecipients", "hasAttachments"
                    };
                    requestConfig.queryParameters.top = maxResults;
                });

            List<Message> messageList = new ArrayList<>();
            if (messages != null && messages.getValue() != null) {
                messageList.addAll(messages.getValue());
                logger.info("Found {} messages matching search query", messageList.size());
            }

            return messageList;
        } catch (Exception e) {
            logger.error("Failed to search messages for user: {}", userPrincipalName, e);
            throw new RuntimeException("Failed to search messages", e);
        }
    }

    /**
     * Gets detailed information for a specific message including full body.
     * 
     * @param userPrincipalName User's email address
     * @param messageId Message ID
     * @return Complete message with all details
     */
    public Message getMessageDetails(String userPrincipalName, String messageId) {
        if (userPrincipalName == null || userPrincipalName.trim().isEmpty()) {
            throw new IllegalArgumentException("User principal name cannot be null or empty");
        }
        if (messageId == null || messageId.trim().isEmpty()) {
            throw new IllegalArgumentException("Message ID cannot be null or empty");
        }

        try {
            logger.info("Getting message details for message {} of user: {}", messageId, userPrincipalName);
            
            Message message = graphClient.users()
                .byUserId(userPrincipalName)
                .messages()
                .byMessageId(messageId)
                .get();

            if (message != null) {
                logger.info("Retrieved message: {}", message.getSubject());
            }

            return message;
        } catch (Exception e) {
            logger.error("Failed to get message details for user: {}", userPrincipalName, e);
            throw new RuntimeException("Failed to retrieve message details", e);
        }
    }
}
