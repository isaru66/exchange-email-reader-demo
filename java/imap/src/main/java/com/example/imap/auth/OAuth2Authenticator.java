package com.example.imap.auth;

import jakarta.mail.Authenticator;
import jakarta.mail.PasswordAuthentication;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * JavaMail Authenticator implementation for OAuth2 authentication.
 * Provides OAuth2 access token as the password for XOAUTH2 authentication mechanism.
 */
public class OAuth2Authenticator extends Authenticator {
    
    private static final Logger logger = LoggerFactory.getLogger(OAuth2Authenticator.class);
    
    private final OAuth2TokenProvider tokenProvider;

    /**
     * Creates a new OAuth2 authenticator.
     * 
     * @param tokenProvider Token provider for acquiring OAuth2 access tokens
     */
    public OAuth2Authenticator(OAuth2TokenProvider tokenProvider) {
        this.tokenProvider = tokenProvider;
    }

    /**
     * Returns password authentication using OAuth2 token.
     * The username is the target mailbox email address.
     * The password is the OAuth2 access token.
     * 
     * @return PasswordAuthentication with email and access token
     */
    @Override
    protected PasswordAuthentication getPasswordAuthentication() {
        try {
            String accessToken = tokenProvider.getAccessToken();
            String userEmail = tokenProvider.getTargetMailbox();
            
            logger.debug("Providing OAuth2 authentication for mailbox: {}", userEmail);
            
            return new PasswordAuthentication(userEmail, accessToken);
            
        } catch (Exception e) {
            logger.error("Failed to get OAuth2 access token for authentication", e);
            throw new RuntimeException("OAuth2 authentication failed", e);
        }
    }
}
