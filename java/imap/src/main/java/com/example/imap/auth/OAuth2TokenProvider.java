package com.example.imap.auth;

import com.example.imap.config.AzureAdConfig;
import com.microsoft.aad.msal4j.ClientCredentialFactory;
import com.microsoft.aad.msal4j.ClientCredentialParameters;
import com.microsoft.aad.msal4j.ConfidentialClientApplication;
import com.microsoft.aad.msal4j.IAuthenticationResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.Collections;
import java.util.concurrent.CompletableFuture;

/**
 * Provides OAuth2 access tokens for IMAP authentication using Azure AD Client Credentials flow.
 * Implements token caching and automatic refresh to minimize authentication requests.
 */
public class OAuth2TokenProvider {
    
    private static final Logger logger = LoggerFactory.getLogger(OAuth2TokenProvider.class);
    
    private final AzureAdConfig config;
    private ConfidentialClientApplication app;
    
    // Token cache
    private volatile String cachedToken;
    private volatile Instant tokenExpiresAt;
    
    // Buffer time before actual expiration to trigger refresh (5 minutes)
    private static final long EXPIRATION_BUFFER_SECONDS = 300;

    /**
     * Creates a new token provider with the specified configuration.
     * 
     * @param config Azure AD configuration
     */
    public OAuth2TokenProvider(AzureAdConfig config) {
        this.config = config;
        initializeApp();
    }

    /**
     * Initializes the confidential client application.
     */
    private void initializeApp() {
        try {
            this.app = ConfidentialClientApplication.builder(
                    config.getClientId(),
                    ClientCredentialFactory.createFromSecret(config.getClientSecret()))
                .authority(config.getAuthority())
                .build();
            
            logger.info("Successfully initialized MSAL4J confidential client application");
        } catch (Exception e) {
            logger.error("Failed to initialize MSAL4J application", e);
            throw new RuntimeException("Failed to initialize OAuth2 token provider", e);
        }
    }

    /**
     * Acquires an OAuth2 access token, using cached token if still valid.
     * 
     * @return Valid access token
     * @throws Exception if token acquisition fails
     */
    public synchronized String getAccessToken() throws Exception {
        // Check if cached token is still valid
        if (isTokenValid()) {
            logger.debug("Using cached access token");
            return cachedToken;
        }
        
        logger.info("Acquiring new access token from Azure AD");
        
        try {
            // Build client credential parameters
            ClientCredentialParameters parameters = ClientCredentialParameters.builder(
                    Collections.singleton(config.getScope()))
                .build();
            
            // Acquire token asynchronously
            CompletableFuture<IAuthenticationResult> future = app.acquireToken(parameters);
            IAuthenticationResult result = future.get();
            
            // Cache the token
            cachedToken = result.accessToken();
            tokenExpiresAt = result.expiresOnDate().toInstant();
            
            logger.info("Successfully acquired access token, expires at: {}", tokenExpiresAt);
            
            return cachedToken;
            
        } catch (Exception e) {
            logger.error("Failed to acquire access token", e);
            throw new Exception("OAuth2 token acquisition failed: " + e.getMessage(), e);
        }
    }

    /**
     * Checks if the cached token is still valid.
     * 
     * @return true if token exists and hasn't expired (with buffer)
     */
    private boolean isTokenValid() {
        if (cachedToken == null || tokenExpiresAt == null) {
            return false;
        }
        
        Instant now = Instant.now();
        Instant expirationThreshold = tokenExpiresAt.minusSeconds(EXPIRATION_BUFFER_SECONDS);
        
        return now.isBefore(expirationThreshold);
    }

    /**
     * Clears the cached token, forcing a fresh acquisition on next request.
     */
    public synchronized void clearCache() {
        logger.debug("Clearing token cache");
        cachedToken = null;
        tokenExpiresAt = null;
    }

    /**
     * Gets the target mailbox email address.
     * 
     * @return The email address of the mailbox to access
     */
    public String getTargetMailbox() {
        return config.getTargetMailbox();
    }
}
