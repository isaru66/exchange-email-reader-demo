package com.example.graph.auth;

import com.azure.identity.ClientSecretCredential;
import com.example.graph.config.GraphConfig;
import com.microsoft.graph.serviceclient.GraphServiceClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Singleton provider for Microsoft Graph Service Client.
 * Manages the lifecycle of the Graph client and ensures only one instance is created.
 */
public class GraphClientProvider {
    private static final Logger logger = LoggerFactory.getLogger(GraphClientProvider.class);
    
    private static GraphClientProvider instance;
    private final GraphServiceClient graphClient;

    /**
     * Private constructor for singleton pattern.
     * Initializes the Graph Service Client with service principal authentication.
     * 
     * @param config GraphConfig containing Azure AD credentials
     */
    private GraphClientProvider(GraphConfig config) {
        logger.info("Initializing Microsoft Graph Service Client");
        
        // Create authentication provider
        GraphAuthProvider authProvider = new GraphAuthProvider(config);
        ClientSecretCredential credential = authProvider.getCredential();
        String[] scopes = authProvider.getScopes();
        
        try {
            // Create Graph Service Client with credential and scopes
            this.graphClient = new GraphServiceClient(credential, scopes);
            
            logger.info("Graph Service Client initialized successfully");
        } catch (Exception e) {
            logger.error("Failed to initialize Graph Service Client", e);
            throw new RuntimeException("Failed to create Graph client", e);
        }
    }

    /**
     * Gets the singleton instance of GraphClientProvider.
     * Creates a new instance if one doesn't exist.
     * 
     * @param config GraphConfig containing Azure AD credentials
     * @return Singleton instance of GraphClientProvider
     */
    public static synchronized GraphClientProvider getInstance(GraphConfig config) {
        if (instance == null) {
            instance = new GraphClientProvider(config);
        }
        return instance;
    }

    /**
     * Gets the singleton instance using default configuration from environment variables.
     * 
     * @return Singleton instance of GraphClientProvider
     */
    public static synchronized GraphClientProvider getInstance() {
        if (instance == null) {
            instance = new GraphClientProvider(new GraphConfig());
        }
        return instance;
    }

    /**
     * Gets the Graph Service Client for making API calls.
     * 
     * @return GraphServiceClient instance
     */
    public GraphServiceClient getGraphClient() {
        return graphClient;
    }

    /**
     * Resets the singleton instance.
     * Useful for testing or when credentials need to be changed.
     */
    public static synchronized void reset() {
        logger.info("Resetting Graph Client Provider instance");
        instance = null;
    }
}
