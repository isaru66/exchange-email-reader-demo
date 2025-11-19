package com.example.graph.auth;

import com.azure.identity.ClientSecretCredential;
import com.azure.identity.ClientSecretCredentialBuilder;
import com.example.graph.config.GraphConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Authentication provider for Microsoft Graph API using service principal (client credentials flow).
 * This class handles the creation of Azure credentials for application-level access to mailboxes.
 */
public class GraphAuthProvider {
    private static final Logger logger = LoggerFactory.getLogger(GraphAuthProvider.class);
    
    private final GraphConfig config;
    private ClientSecretCredential credential;

    /**
     * Constructor that initializes the authentication provider with configuration.
     * 
     * @param config GraphConfig containing Azure AD credentials
     */
    public GraphAuthProvider(GraphConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("GraphConfig cannot be null");
        }
        this.config = config;
        this.config.validate();
    }

    /**
     * Gets or creates the client secret credential for service principal authentication.
     * Uses Client Credentials Flow - suitable for server-to-server authentication without user interaction.
     * 
     * @return ClientSecretCredential for authenticating Graph API requests
     * @throws RuntimeException if credential creation fails
     */
    public ClientSecretCredential getCredential() {
        if (credential == null) {
            try {
                logger.info("Creating client secret credential for tenant: {}", config.getTenantId());
                
                credential = new ClientSecretCredentialBuilder()
                    .clientId(config.getClientId())
                    .clientSecret(config.getClientSecret())
                    .tenantId(config.getTenantId())
                    .build();
                
                logger.info("Client secret credential created successfully");
            } catch (Exception e) {
                logger.error("Failed to create client secret credential", e);
                throw new RuntimeException("Failed to create Azure credential", e);
            }
        }
        return credential;
    }

    /**
     * Gets the Graph API scope for client credentials flow.
     * For service principal authentication, the scope is always "https://graph.microsoft.com/.default"
     * 
     * @return Array of scopes required for Graph API access
     */
    public String[] getScopes() {
        return new String[] { config.getGraphScope() };
    }

    /**
     * Validates that the credential can be created successfully.
     * This method attempts to create the credential and returns true if successful.
     * 
     * @return true if credential is valid, false otherwise
     */
    public boolean validateCredential() {
        try {
            getCredential();
            return true;
        } catch (Exception e) {
            logger.error("Credential validation failed", e);
            return false;
        }
    }
}
