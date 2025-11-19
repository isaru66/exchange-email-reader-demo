package com.example.imap.mail;

import jakarta.mail.*;
import jakarta.mail.search.SearchTerm;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Manages mailbox folder operations including listing, opening, and navigating folders.
 */
public class MailboxManager {
    
    private static final Logger logger = LoggerFactory.getLogger(MailboxManager.class);
    
    private final Store store;

    /**
     * Creates a new mailbox manager for the connected store.
     * 
     * @param store Connected IMAP store
     */
    public MailboxManager(Store store) {
        this.store = store;
    }

    /**
     * Lists all folders in the mailbox.
     * 
     * @return List of folder names
     * @throws MessagingException if folder listing fails
     */
    public List<String> listFolders() throws MessagingException {
        logger.info("Listing all folders");
        
        Folder defaultFolder = store.getDefaultFolder();
        Folder[] folders = defaultFolder.list("*");
        
        List<String> folderNames = new ArrayList<>();
        for (Folder folder : folders) {
            folderNames.add(folder.getFullName());
            logger.debug("Found folder: {}", folder.getFullName());
        }
        
        logger.info("Found {} folders", folderNames.size());
        return folderNames;
    }

    /**
     * Opens a folder for reading.
     * 
     * @param folderName Name of the folder to open (e.g., "INBOX")
     * @param readOnly Whether to open in read-only mode
     * @return Opened folder
     * @throws MessagingException if folder operation fails
     */
    public Folder openFolder(String folderName, boolean readOnly) throws MessagingException {
        logger.info("Opening folder: {} (readOnly={})", folderName, readOnly);
        
        Folder folder = store.getFolder(folderName);
        
        if (!folder.exists()) {
            throw new MessagingException("Folder does not exist: " + folderName);
        }
        
        int mode = readOnly ? Folder.READ_ONLY : Folder.READ_WRITE;
        folder.open(mode);
        
        logger.info("Folder opened successfully: {} (message count: {})", 
                   folderName, folder.getMessageCount());
        
        return folder;
    }

    /**
     * Opens the INBOX folder.
     * 
     * @param readOnly Whether to open in read-only mode
     * @return Opened INBOX folder
     * @throws MessagingException if folder operation fails
     */
    public Folder openInbox(boolean readOnly) throws MessagingException {
        return openFolder("INBOX", readOnly);
    }

    /**
     * Closes a folder safely.
     * 
     * @param folder Folder to close
     * @param expunge Whether to expunge deleted messages
     */
    public void closeFolder(Folder folder, boolean expunge) {
        if (folder != null && folder.isOpen()) {
            try {
                folder.close(expunge);
                logger.info("Closed folder: {}", folder.getFullName());
            } catch (MessagingException e) {
                logger.error("Error closing folder: {}", folder.getFullName(), e);
            }
        }
    }

    /**
     * Gets folder information.
     * 
     * @param folderName Name of the folder
     * @return Folder information as string
     * @throws MessagingException if folder operation fails
     */
    public String getFolderInfo(String folderName) throws MessagingException {
        Folder folder = store.getFolder(folderName);
        
        if (!folder.exists()) {
            return "Folder does not exist: " + folderName;
        }
        
        // Open temporarily to get info
        boolean wasOpen = folder.isOpen();
        if (!wasOpen) {
            folder.open(Folder.READ_ONLY);
        }
        
        StringBuilder info = new StringBuilder();
        info.append("Folder: ").append(folder.getFullName()).append("\n");
        info.append("Total Messages: ").append(folder.getMessageCount()).append("\n");
        info.append("New Messages: ").append(folder.getNewMessageCount()).append("\n");
        info.append("Unread Messages: ").append(folder.getUnreadMessageCount()).append("\n");
        
        if (!wasOpen) {
            folder.close(false);
        }
        
        return info.toString();
    }

    /**
     * Retrieves messages from a folder with pagination.
     * 
     * @param folder The folder to retrieve messages from
     * @param start Start index (1-based)
     * @param count Number of messages to retrieve
     * @return Array of messages
     * @throws MessagingException if message retrieval fails
     */
    public Message[] getMessages(Folder folder, int start, int count) throws MessagingException {
        int totalMessages = folder.getMessageCount();
        
        if (start < 1) {
            start = 1;
        }
        
        int end = Math.min(start + count - 1, totalMessages);
        
        if (start > totalMessages) {
            logger.warn("Start index {} exceeds total message count {}", start, totalMessages);
            return new Message[0];
        }
        
        logger.info("Retrieving messages {}-{} from folder {}", start, end, folder.getFullName());
        
        Message[] messages = folder.getMessages(start, end);
        
        // Pre-fetch common headers to improve performance
        FetchProfile fetchProfile = new FetchProfile();
        fetchProfile.add(FetchProfile.Item.ENVELOPE);
        fetchProfile.add(FetchProfile.Item.FLAGS);
        fetchProfile.add(FetchProfile.Item.CONTENT_INFO);
        folder.fetch(messages, fetchProfile);
        
        return messages;
    }

    /**
     * Retrieves the latest N messages from a folder.
     * 
     * @param folder The folder to retrieve messages from
     * @param count Number of latest messages to retrieve
     * @return Array of messages
     * @throws MessagingException if message retrieval fails
     */
    public Message[] getLatestMessages(Folder folder, int count) throws MessagingException {
        int totalMessages = folder.getMessageCount();
        
        if (totalMessages == 0) {
            logger.info("No messages in folder {}", folder.getFullName());
            return new Message[0];
        }
        
        int start = Math.max(1, totalMessages - count + 1);
        
        return getMessages(folder, start, count);
    }

    /**
     * Searches for messages in a folder based on search term.
     * 
     * @param folder The folder to search in
     * @param searchTerm Search criteria
     * @return Array of matching messages
     * @throws MessagingException if search fails
     */
    public Message[] searchMessages(Folder folder, SearchTerm searchTerm) throws MessagingException {
        logger.info("Searching messages in folder: {}", folder.getFullName());
        
        Message[] messages = folder.search(searchTerm);
        
        logger.info("Found {} matching messages", messages.length);
        
        return messages;
    }
}
