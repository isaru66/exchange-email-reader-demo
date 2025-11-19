package com.example.imap.config;

/**
 * Configuration class for Azure AD application settings.
 * This stores the credentials and settings needed for OAuth2 authentication.
 */
public class AzureAdConfig {
    
    private final String clientId;
    private final String tenantId;
    private final String clientSecret;
    private final String authority;
    private final String scope;
    private final String targetMailbox;

    /**
     * Creates a new Azure AD configuration.
     * 
     * @param clientId The Application (client) ID from Azure AD app registration
     * @param tenantId The Directory (tenant) ID from Azure AD
     * @param clientSecret The client secret value
     * @param targetMailbox The email address of the mailbox to access
     */
    public AzureAdConfig(String clientId, String tenantId, String clientSecret, String targetMailbox) {
        this.clientId = clientId;
        this.tenantId = tenantId;
        this.clientSecret = clientSecret;
        this.targetMailbox = targetMailbox;
        this.authority = "https://login.microsoftonline.com/" + tenantId;
        this.scope = "https://outlook.office365.com/.default";
    }

    /**
     * Creates configuration from environment variables.
     * Expected variables:
     * - AZURE_CLIENT_ID
     * - AZURE_TENANT_ID
     * - AZURE_CLIENT_SECRET
     * - TARGET_MAILBOX
     */
    public static AzureAdConfig fromEnvironment() {
        String clientId = getEnvOrThrow("AZURE_CLIENT_ID");
        String tenantId = getEnvOrThrow("AZURE_TENANT_ID");
        String clientSecret = getEnvOrThrow("AZURE_CLIENT_SECRET");
        String targetMailbox = getEnvOrThrow("TARGET_MAILBOX");
        
        return new AzureAdConfig(clientId, tenantId, clientSecret, targetMailbox);
    }

    private static String getEnvOrThrow(String varName) {
        String value = System.getenv(varName);
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalStateException("Required environment variable not set: " + varName);
        }
        return value;
    }

    public String getClientId() {
        return clientId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getClientSecret() {
        return clientSecret;
    }

    public String getAuthority() {
        return authority;
    }

    public String getScope() {
        return scope;
    }

    public String getTargetMailbox() {
        return targetMailbox;
    }
}
