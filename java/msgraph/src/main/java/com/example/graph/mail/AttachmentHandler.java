package com.example.graph.mail;

import com.example.graph.auth.GraphClientProvider;
import com.microsoft.graph.models.Attachment;
import com.microsoft.graph.models.AttachmentCollectionResponse;
import com.microsoft.graph.models.FileAttachment;
import com.microsoft.graph.serviceclient.GraphServiceClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Handler for email attachments (Phase 3).
 * Provides methods to list, retrieve, and save attachments from messages.
 */
public class AttachmentHandler {
    private static final Logger logger = LoggerFactory.getLogger(AttachmentHandler.class);
    
    private final GraphServiceClient graphClient;

    /**
     * Constructor that initializes the handler with a Graph client provider.
     * 
     * @param clientProvider GraphClientProvider instance
     */
    public AttachmentHandler(GraphClientProvider clientProvider) {
        if (clientProvider == null) {
            throw new IllegalArgumentException("GraphClientProvider cannot be null");
        }
        this.graphClient = clientProvider.getGraphClient();
    }

    /**
     * Constructor that initializes with default client provider.
     */
    public AttachmentHandler() {
        this(GraphClientProvider.getInstance());
    }

    /**
     * Lists all attachments for a specific message.
     * 
     * @param userPrincipalName User's email address
     * @param messageId Message ID
     * @return List of attachments
     */
    public List<Attachment> listAttachments(String userPrincipalName, String messageId) {
        if (userPrincipalName == null || userPrincipalName.trim().isEmpty()) {
            throw new IllegalArgumentException("User principal name cannot be null or empty");
        }
        if (messageId == null || messageId.trim().isEmpty()) {
            throw new IllegalArgumentException("Message ID cannot be null or empty");
        }

        try {
            logger.info("Listing attachments for message {} of user: {}", messageId, userPrincipalName);
            
            AttachmentCollectionResponse attachments = graphClient.users()
                .byUserId(userPrincipalName)
                .messages()
                .byMessageId(messageId)
                .attachments()
                .get();

            List<Attachment> attachmentList = new ArrayList<>();
            if (attachments != null && attachments.getValue() != null) {
                attachmentList.addAll(attachments.getValue());
                logger.info("Found {} attachments", attachmentList.size());
            }

            return attachmentList;
        } catch (Exception e) {
            logger.error("Failed to list attachments for message {} of user: {}", messageId, userPrincipalName, e);
            throw new RuntimeException("Failed to list attachments", e);
        }
    }

    /**
     * Gets a specific attachment by ID.
     * 
     * @param userPrincipalName User's email address
     * @param messageId Message ID
     * @param attachmentId Attachment ID
     * @return Attachment object
     */
    public Attachment getAttachment(String userPrincipalName, String messageId, String attachmentId) {
        if (userPrincipalName == null || userPrincipalName.trim().isEmpty()) {
            throw new IllegalArgumentException("User principal name cannot be null or empty");
        }
        if (messageId == null || messageId.trim().isEmpty()) {
            throw new IllegalArgumentException("Message ID cannot be null or empty");
        }
        if (attachmentId == null || attachmentId.trim().isEmpty()) {
            throw new IllegalArgumentException("Attachment ID cannot be null or empty");
        }

        try {
            logger.info("Getting attachment {} from message {} of user: {}", 
                       attachmentId, messageId, userPrincipalName);
            
            Attachment attachment = graphClient.users()
                .byUserId(userPrincipalName)
                .messages()
                .byMessageId(messageId)
                .attachments()
                .byAttachmentId(attachmentId)
                .get();

            if (attachment != null) {
                logger.info("Retrieved attachment: {}", attachment.getName());
            }

            return attachment;
        } catch (Exception e) {
            logger.error("Failed to get attachment {} from message {} of user: {}", 
                        attachmentId, messageId, userPrincipalName, e);
            throw new RuntimeException("Failed to retrieve attachment", e);
        }
    }

    /**
     * Downloads a file attachment and saves it to disk.
     * 
     * @param userPrincipalName User's email address
     * @param messageId Message ID
     * @param attachmentId Attachment ID
     * @param outputDirectory Directory to save the file
     * @return File object representing the saved file
     */
    public File downloadAttachment(String userPrincipalName, String messageId, 
                                   String attachmentId, String outputDirectory) {
        if (userPrincipalName == null || userPrincipalName.trim().isEmpty()) {
            throw new IllegalArgumentException("User principal name cannot be null or empty");
        }
        if (messageId == null || messageId.trim().isEmpty()) {
            throw new IllegalArgumentException("Message ID cannot be null or empty");
        }
        if (attachmentId == null || attachmentId.trim().isEmpty()) {
            throw new IllegalArgumentException("Attachment ID cannot be null or empty");
        }
        if (outputDirectory == null || outputDirectory.trim().isEmpty()) {
            throw new IllegalArgumentException("Output directory cannot be null or empty");
        }

        try {
            logger.info("Downloading attachment {} from message {} of user: {}", 
                       attachmentId, messageId, userPrincipalName);
            
            // Get the attachment
            Attachment attachment = getAttachment(userPrincipalName, messageId, attachmentId);
            
            if (!(attachment instanceof FileAttachment)) {
                throw new IllegalArgumentException("Attachment is not a file attachment");
            }

            FileAttachment fileAttachment = (FileAttachment) attachment;
            byte[] contentBytes = fileAttachment.getContentBytes();
            
            if (contentBytes == null || contentBytes.length == 0) {
                throw new RuntimeException("Attachment content is empty");
            }

            // Create output directory if it doesn't exist
            File dir = new File(outputDirectory);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            // Save the file
            String fileName = fileAttachment.getName();
            File outputFile = new File(dir, fileName);
            
            try (FileOutputStream fos = new FileOutputStream(outputFile)) {
                fos.write(contentBytes);
                logger.info("Saved attachment to: {}", outputFile.getAbsolutePath());
            }

            return outputFile;
        } catch (IOException e) {
            logger.error("Failed to save attachment to disk", e);
            throw new RuntimeException("Failed to save attachment", e);
        } catch (Exception e) {
            logger.error("Failed to download attachment {} from message {} of user: {}", 
                        attachmentId, messageId, userPrincipalName, e);
            throw new RuntimeException("Failed to download attachment", e);
        }
    }

    /**
     * Downloads all attachments from a message to a directory.
     * 
     * @param userPrincipalName User's email address
     * @param messageId Message ID
     * @param outputDirectory Directory to save the files
     * @return List of downloaded files
     */
    public List<File> downloadAllAttachments(String userPrincipalName, String messageId, 
                                            String outputDirectory) {
        if (userPrincipalName == null || userPrincipalName.trim().isEmpty()) {
            throw new IllegalArgumentException("User principal name cannot be null or empty");
        }
        if (messageId == null || messageId.trim().isEmpty()) {
            throw new IllegalArgumentException("Message ID cannot be null or empty");
        }
        if (outputDirectory == null || outputDirectory.trim().isEmpty()) {
            throw new IllegalArgumentException("Output directory cannot be null or empty");
        }

        List<File> downloadedFiles = new ArrayList<>();

        try {
            logger.info("Downloading all attachments from message {} of user: {}", 
                       messageId, userPrincipalName);
            
            // Get all attachments
            List<Attachment> attachments = listAttachments(userPrincipalName, messageId);
            
            if (attachments.isEmpty()) {
                logger.info("No attachments found for message {}", messageId);
                return downloadedFiles;
            }

            // Download each file attachment
            for (Attachment attachment : attachments) {
                if (attachment instanceof FileAttachment) {
                    try {
                        File file = downloadAttachment(userPrincipalName, messageId, 
                                                      attachment.getId(), outputDirectory);
                        downloadedFiles.add(file);
                    } catch (Exception e) {
                        logger.error("Failed to download attachment: {}", attachment.getName(), e);
                        // Continue with next attachment
                    }
                } else {
                    logger.info("Skipping non-file attachment: {}", attachment.getName());
                }
            }

            logger.info("Downloaded {} of {} attachments", downloadedFiles.size(), attachments.size());
            return downloadedFiles;
        } catch (Exception e) {
            logger.error("Failed to download all attachments from message {} of user: {}", 
                        messageId, userPrincipalName, e);
            throw new RuntimeException("Failed to download all attachments", e);
        }
    }

    /**
     * Gets the content of a file attachment as a byte array.
     * 
     * @param userPrincipalName User's email address
     * @param messageId Message ID
     * @param attachmentId Attachment ID
     * @return Byte array containing attachment content
     */
    public byte[] getAttachmentContent(String userPrincipalName, String messageId, String attachmentId) {
        try {
            logger.info("Getting content for attachment {} from message {} of user: {}", 
                       attachmentId, messageId, userPrincipalName);
            
            Attachment attachment = getAttachment(userPrincipalName, messageId, attachmentId);
            
            if (!(attachment instanceof FileAttachment)) {
                throw new IllegalArgumentException("Attachment is not a file attachment");
            }

            FileAttachment fileAttachment = (FileAttachment) attachment;
            byte[] contentBytes = fileAttachment.getContentBytes();
            
            if (contentBytes == null) {
                throw new RuntimeException("Attachment content is null");
            }

            logger.info("Retrieved {} bytes for attachment: {}", contentBytes.length, fileAttachment.getName());
            return contentBytes;
        } catch (Exception e) {
            logger.error("Failed to get attachment content for attachment {} from message {} of user: {}", 
                        attachmentId, messageId, userPrincipalName, e);
            throw new RuntimeException("Failed to get attachment content", e);
        }
    }
}
