package com.example.graph.mail;

import com.example.graph.auth.GraphClientProvider;
import com.microsoft.graph.models.MailFolder;
import com.microsoft.graph.models.MailFolderCollectionResponse;
import com.microsoft.graph.models.Message;
import com.microsoft.graph.models.MessageCollectionResponse;
import com.microsoft.graph.serviceclient.GraphServiceClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Service class for Microsoft Graph mail operations.
 * Provides high-level methods for working with Exchange/Outlook mailboxes using service principal authentication.
 */
public class GraphMailService {
    private static final Logger logger = LoggerFactory.getLogger(GraphMailService.class);
    
    private final GraphServiceClient graphClient;

    /**
     * Constructor that initializes the service with a Graph client provider.
     * 
     * @param clientProvider GraphClientProvider instance
     */
    public GraphMailService(GraphClientProvider clientProvider) {
        if (clientProvider == null) {
            throw new IllegalArgumentException("GraphClientProvider cannot be null");
        }
        this.graphClient = clientProvider.getGraphClient();
    }

    /**
     * Constructor that initializes the service with default client provider.
     */
    public GraphMailService() {
        this(GraphClientProvider.getInstance());
    }

    /**
     * Lists messages from a specific user's inbox.
     * Uses service principal authentication to access the mailbox.
     * 
     * @param userPrincipalName User's email address (e.g., "user@contoso.com")
     * @param maxResults Maximum number of messages to retrieve
     * @return List of messages from the user's inbox
     */
    public List<Message> listInboxMessages(String userPrincipalName, int maxResults) {
        if (userPrincipalName == null || userPrincipalName.trim().isEmpty()) {
            throw new IllegalArgumentException("User principal name cannot be null or empty");
        }

        try {
            logger.info("Listing inbox messages for user: {}", userPrincipalName);
            
            MessageCollectionResponse messages = graphClient.users()
                .byUserId(userPrincipalName)
                .mailFolders()
                .byMailFolderId("inbox")
                .messages()
                .get(requestConfig -> {
                    requestConfig.queryParameters.select = new String[] { 
                        "from", "isRead", "receivedDateTime", "subject", 
                        "bodyPreview", "toRecipients", "hasAttachments", "importance"
                    };
                    requestConfig.queryParameters.top = maxResults;
                    requestConfig.queryParameters.orderby = new String[] { 
                        "receivedDateTime DESC" 
                    };
                });

            List<Message> messageList = new ArrayList<>();
            if (messages != null && messages.getValue() != null) {
                messageList.addAll(messages.getValue());
                logger.info("Retrieved {} messages from inbox", messageList.size());
            }

            return messageList;
        } catch (Exception e) {
            logger.error("Failed to list inbox messages for user: {}", userPrincipalName, e);
            throw new RuntimeException("Failed to retrieve inbox messages", e);
        }
    }

    /**
     * Lists all mail folders for a specific user.
     * 
     * @param userPrincipalName User's email address
     * @return List of mail folders
     */
    public List<MailFolder> listMailFolders(String userPrincipalName) {
        if (userPrincipalName == null || userPrincipalName.trim().isEmpty()) {
            throw new IllegalArgumentException("User principal name cannot be null or empty");
        }

        try {
            logger.info("Listing mail folders for user: {}", userPrincipalName);
            
            MailFolderCollectionResponse folders = graphClient.users()
                .byUserId(userPrincipalName)
                .mailFolders()
                .get();

            List<MailFolder> folderList = new ArrayList<>();
            if (folders != null && folders.getValue() != null) {
                folderList.addAll(folders.getValue());
                logger.info("Retrieved {} mail folders", folderList.size());
            }

            return folderList;
        } catch (Exception e) {
            logger.error("Failed to list mail folders for user: {}", userPrincipalName, e);
            throw new RuntimeException("Failed to retrieve mail folders", e);
        }
    }

    /**
     * Gets a specific message by ID for a user.
     * 
     * @param userPrincipalName User's email address
     * @param messageId Message ID
     * @return Message object
     */
    public Message getMessage(String userPrincipalName, String messageId) {
        if (userPrincipalName == null || userPrincipalName.trim().isEmpty()) {
            throw new IllegalArgumentException("User principal name cannot be null or empty");
        }
        if (messageId == null || messageId.trim().isEmpty()) {
            throw new IllegalArgumentException("Message ID cannot be null or empty");
        }

        try {
            logger.info("Getting message {} for user: {}", messageId, userPrincipalName);
            
            Message message = graphClient.users()
                .byUserId(userPrincipalName)
                .messages()
                .byMessageId(messageId)
                .get();

            logger.info("Retrieved message: {}", message.getSubject());
            return message;
        } catch (Exception e) {
            logger.error("Failed to get message {} for user: {}", messageId, userPrincipalName, e);
            throw new RuntimeException("Failed to retrieve message", e);
        }
    }

    /**
     * Lists messages from a specific mail folder.
     * 
     * @param userPrincipalName User's email address
     * @param folderId Folder ID or well-known folder name (inbox, sentitems, drafts, deleteditems)
     * @param maxResults Maximum number of messages to retrieve
     * @return List of messages from the folder
     */
    public List<Message> listFolderMessages(String userPrincipalName, String folderId, int maxResults) {
        if (userPrincipalName == null || userPrincipalName.trim().isEmpty()) {
            throw new IllegalArgumentException("User principal name cannot be null or empty");
        }
        if (folderId == null || folderId.trim().isEmpty()) {
            throw new IllegalArgumentException("Folder ID cannot be null or empty");
        }

        try {
            logger.info("Listing messages from folder {} for user: {}", folderId, userPrincipalName);
            
            MessageCollectionResponse messages = graphClient.users()
                .byUserId(userPrincipalName)
                .mailFolders()
                .byMailFolderId(folderId)
                .messages()
                .get(requestConfig -> {
                    requestConfig.queryParameters.select = new String[] { 
                        "from", "isRead", "receivedDateTime", "subject", 
                        "bodyPreview", "toRecipients", "hasAttachments", "importance"
                    };
                    requestConfig.queryParameters.top = maxResults;
                    requestConfig.queryParameters.orderby = new String[] { 
                        "receivedDateTime DESC" 
                    };
                });

            List<Message> messageList = new ArrayList<>();
            if (messages != null && messages.getValue() != null) {
                messageList.addAll(messages.getValue());
                logger.info("Retrieved {} messages from folder", messageList.size());
            }

            return messageList;
        } catch (Exception e) {
            logger.error("Failed to list messages from folder {} for user: {}", folderId, userPrincipalName, e);
            throw new RuntimeException("Failed to retrieve folder messages", e);
        }
    }
}
