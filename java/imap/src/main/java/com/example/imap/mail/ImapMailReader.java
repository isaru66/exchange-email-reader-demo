package com.example.imap.mail;

import com.example.imap.auth.OAuth2Authenticator;
import com.example.imap.auth.OAuth2TokenProvider;
import jakarta.mail.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Properties;

/**
 * IMAP mail reader with OAuth2 authentication for Microsoft Exchange/Outlook.
 * Handles connection setup, mailbox access, and message retrieval.
 */
public class ImapMailReader {
    
    private static final Logger logger = LoggerFactory.getLogger(ImapMailReader.class);
    
    // IMAP server settings for Microsoft Outlook
    private static final String IMAP_HOST = "outlook.office365.com";
    private static final String IMAP_PORT = "993";
    
    private final OAuth2TokenProvider tokenProvider;
    private final Session session;
    private Store store;

    /**
     * Creates a new IMAP mail reader with OAuth2 authentication.
     * 
     * @param tokenProvider Token provider for OAuth2 authentication
     */
    public ImapMailReader(OAuth2TokenProvider tokenProvider) {
        this.tokenProvider = tokenProvider;
        this.session = createImapSession();
    }

    /**
     * Creates and configures a JavaMail session for IMAP with OAuth2.
     * 
     * @return Configured Session instance
     */
    private Session createImapSession() {
        Properties props = new Properties();
        
        // IMAP server settings
        props.put("mail.imap.host", IMAP_HOST);
        props.put("mail.imap.port", IMAP_PORT);
        props.put("mail.imap.ssl.enable", "true");
        props.put("mail.imap.auth", "true");
        
        // OAuth2 authentication mechanism
        props.put("mail.imap.auth.mechanisms", "XOAUTH2");
        
        // StartTLS settings
        props.put("mail.imap.starttls.enable", "true");
        props.put("mail.imap.starttls.required", "true");
        
        // Connection timeout settings (30 seconds)
        props.put("mail.imap.connectiontimeout", "30000");
        props.put("mail.imap.timeout", "30000");
        props.put("mail.imap.writetimeout", "30000");
        
        // Enable debug output (can be disabled in production)
        props.put("mail.debug", "false");
        props.put("mail.debug.auth", "false");
        
        // Create OAuth2 authenticator
        OAuth2Authenticator authenticator = new OAuth2Authenticator(tokenProvider);
        
        logger.info("Creating JavaMail session with OAuth2 authentication");
        
        return Session.getInstance(props, authenticator);
    }

    /**
     * Connects to the IMAP store using OAuth2 authentication.
     * 
     * @throws MessagingException if connection fails
     */
    public void connect() throws MessagingException {
        try {
            logger.info("Connecting to IMAP server: {}", IMAP_HOST);
            
            // Get the IMAP store
            store = session.getStore("imap");
            
            // Connect with OAuth2 credentials
            String userEmail = tokenProvider.getTargetMailbox();
            String accessToken = tokenProvider.getAccessToken();
            
            store.connect(IMAP_HOST, userEmail, accessToken);
            
            logger.info("Successfully connected to IMAP store for mailbox: {}", userEmail);
            
        } catch (MessagingException e) {
            logger.error("Failed to connect to IMAP store", e);
            throw e;
        } catch (Exception e) {
            logger.error("Error during IMAP connection", e);
            throw new MessagingException("IMAP connection failed", e);
        }
    }

    /**
     * Disconnects from the IMAP store and closes all resources.
     */
    public void disconnect() {
        if (store != null && store.isConnected()) {
            try {
                store.close();
                logger.info("Disconnected from IMAP store");
            } catch (MessagingException e) {
                logger.error("Error while closing IMAP store", e);
            }
        }
    }

    /**
     * Checks if the store is currently connected.
     * 
     * @return true if connected, false otherwise
     */
    public boolean isConnected() {
        return store != null && store.isConnected();
    }

    /**
     * Gets the connected IMAP store.
     * 
     * @return The IMAP Store instance
     * @throws IllegalStateException if not connected
     */
    public Store getStore() {
        if (!isConnected()) {
            throw new IllegalStateException("Not connected to IMAP store. Call connect() first.");
        }
        return store;
    }

    /**
     * Gets the JavaMail session.
     * 
     * @return The Session instance
     */
    public Session getSession() {
        return session;
    }
}
