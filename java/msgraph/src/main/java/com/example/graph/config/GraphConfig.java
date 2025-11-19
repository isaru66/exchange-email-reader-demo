package com.example.graph.config;

/**
 * Configuration class for Microsoft Graph API authentication using service principal (client credentials).
 * Credentials should be loaded from environment variables for security.
 */
public class GraphConfig {
    private final String clientId;
    private final String tenantId;
    private final String clientSecret;
    private final String authorityUrl;
    private final String graphScope;

    /**
     * Constructor that initializes configuration from environment variables.
     * 
     * Required environment variables:
     * - AZURE_CLIENT_ID: Application (client) ID from Azure AD app registration
     * - AZURE_TENANT_ID: Directory (tenant) ID from Azure AD
     * - AZURE_CLIENT_SECRET: Client secret value from Azure AD app registration
     */
    public GraphConfig() {
        this.clientId = getEnvOrThrow("AZURE_CLIENT_ID");
        this.tenantId = getEnvOrThrow("AZURE_TENANT_ID");
        this.clientSecret = getEnvOrThrow("AZURE_CLIENT_SECRET");
        this.authorityUrl = "https://login.microsoftonline.com/" + this.tenantId;
        this.graphScope = "https://graph.microsoft.com/.default";
    }

    /**
     * Constructor for custom configuration (useful for testing).
     */
    public GraphConfig(String clientId, String tenantId, String clientSecret) {
        if (clientId == null || clientId.trim().isEmpty()) {
            throw new IllegalArgumentException("Client ID cannot be null or empty");
        }
        if (tenantId == null || tenantId.trim().isEmpty()) {
            throw new IllegalArgumentException("Tenant ID cannot be null or empty");
        }
        if (clientSecret == null || clientSecret.trim().isEmpty()) {
            throw new IllegalArgumentException("Client Secret cannot be null or empty");
        }

        this.clientId = clientId;
        this.tenantId = tenantId;
        this.clientSecret = clientSecret;
        this.authorityUrl = "https://login.microsoftonline.com/" + this.tenantId;
        this.graphScope = "https://graph.microsoft.com/.default";
    }

    private String getEnvOrThrow(String envVarName) {
        String value = System.getenv(envVarName);
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalStateException(
                String.format("Environment variable %s is not set. Please configure Azure AD credentials.", envVarName)
            );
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

    public String getAuthorityUrl() {
        return authorityUrl;
    }

    public String getGraphScope() {
        return graphScope;
    }

    /**
     * Validates that all required configuration is present.
     * 
     * @throws IllegalStateException if any required configuration is missing
     */
    public void validate() {
        if (clientId == null || clientId.trim().isEmpty()) {
            throw new IllegalStateException("Client ID is not configured");
        }
        if (tenantId == null || tenantId.trim().isEmpty()) {
            throw new IllegalStateException("Tenant ID is not configured");
        }
        if (clientSecret == null || clientSecret.trim().isEmpty()) {
            throw new IllegalStateException("Client Secret is not configured");
        }
    }
}
