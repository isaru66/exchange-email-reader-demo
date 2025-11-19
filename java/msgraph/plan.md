# Microsoft Graph API Email Access - Implementation Plan

## Overview
This plan outlines the implementation of Microsoft Graph API to read and manage emails from Microsoft Exchange/Outlook using the Graph SDK for Java.

## Prerequisites

### 1. Azure AD App Registration (Service Principal)
- [ ] Create an Azure AD application in the Azure Portal
- [ ] Configure API permissions (Application permissions, not Delegated):
  - `Mail.ReadBasic.All` (Application) - Least privileged for reading messages
  - `Mail.Read.All` (Application) - For full read access to all mailboxes
  - `Mail.ReadWrite.All` (Application) - For read and write operations
  - `Mail.Send` (Application) - For sending email as any user
  - **Grant admin consent** (required for application permissions)
- [ ] Note the Application (client) ID
- [ ] Note the Directory (tenant) ID
- [ ] Create a client secret and save it securely
- [ ] Note the client secret value (cannot be retrieved later)
- [ ] Optional: Configure application access policies to restrict mailbox access to specific users/groups

### 2. Dependencies
Add the following Maven dependencies to `pom.xml`:
- [ ] `com.microsoft.graph:microsoft-graph:6.0.0+` (Microsoft Graph SDK)
- [ ] `com.azure:azure-identity:1.11.0+` (Azure Identity for authentication)
- [ ] `org.slf4j:slf4j-api` and `org.slf4j:slf4j-simple` (logging)

## Implementation Steps

### Phase 1: Authentication Setup

#### 1.1 Create Azure AD Configuration Class
- [ ] Create `GraphConfig.java` to store:
  - Client ID
  - Tenant ID
  - Client Secret
  - Authority URL: `https://login.microsoftonline.com/{tenantId}`
  - Graph Scope: `https://graph.microsoft.com/.default` (for client credentials)

#### 1.2 Implement Authentication Provider (Service Principal)
- [ ] Create `GraphAuthProvider.java` class
- [ ] Use **Client Credentials Flow** (service principal authentication):
  - No user interaction required
  - App authenticates with client ID and client secret
  - Accesses mailboxes using application permissions
- [ ] Implement using Azure Identity library:
    ```java
    // Client Credentials Flow (service principal with client secret)
    ClientSecretCredential credential = new ClientSecretCredentialBuilder()
        .clientId(clientId)
        .clientSecret(clientSecret)
        .tenantId(tenantId)
        .build();
    
    // Scopes for client credentials flow
    String[] scopes = new String[] { "https://graph.microsoft.com/.default" };
    
    // Create Graph client
    GraphServiceClient graphClient = new GraphServiceClient(credential, scopes);
    ```
- [ ] Handle token acquisition and refresh automatically (handled by Azure Identity)
- [ ] Implement error handling for authentication failures
- [ ] Note: Access specific user mailboxes using `.users().byUserId(userPrincipalName)` instead of `.me()`

### Phase 2: Microsoft Graph Client Setup

#### 2.1 Initialize Graph Service Client
- [ ] Create `GraphClientProvider.java` class
- [ ] Initialize `GraphServiceClient` with credential provider
- [ ] Configure request timeout and retry policies
- [ ] Implement singleton pattern for client reuse

#### 2.2 Create Graph Service Wrapper
- [ ] Create `GraphMailService.java` class
- [ ] Implement methods for common operations:
  - Get user profile
  - List messages
  - Get message details
  - Send messages
  - Manage folders

### Phase 3: Email Reading Implementation

#### 3.1 List Messages from Inbox (Service Principal Access)
- [ ] Implement `getInbox(String userPrincipalName)` method:
  ```java
  // Access specific user's mailbox using service principal
  MessageCollectionResponse messages = graphClient.users()
      .byUserId(userPrincipalName) // e.g., "user@contoso.com"
      .mailFolders()
      .byMailFolderId("inbox")
      .messages()
      .get(requestConfig -> {
          requestConfig.queryParameters.select = new String[] { 
              "from", "isRead", "receivedDateTime", "subject", 
              "body", "toRecipients", "hasAttachments" 
          };
          requestConfig.queryParameters.top = 25;
          requestConfig.queryParameters.orderby = new String[] { 
              "receivedDateTime DESC" 
          };
      });
  ```
- [ ] Handle pagination using `@odata.nextLink`
- [ ] Parse message collection response
- [ ] Note: Use `.users().byUserId(userPrincipalName)` instead of `.me()` for service principal access

#### 3.2 Access Specific Mail Folders
- [ ] List all mail folders
- [ ] Access well-known folders (inbox, sent items, drafts, deleted items)
- [ ] Access custom folders by ID
- [ ] Implement folder hierarchy navigation

#### 3.3 Retrieve Message Details
- [ ] Get individual message by ID
- [ ] Extract message properties:
  - Subject
  - From (sender)
  - To/CC/BCC recipients
  - Received date/time
  - Body (text/html)
  - Importance
  - Categories
  - Read status
- [ ] Handle multipart body content
- [ ] Convert UTC timestamps to local time zone

#### 3.4 Handle Attachments
- [ ] List attachments for a message
- [ ] Download attachment content
- [ ] Handle different attachment types (file, item, reference)
- [ ] Save attachments to disk

#### 3.5 Query and Filter Messages
- [ ] Implement filtering using `$filter` query parameter:
  - Filter by sender
  - Filter by date range
  - Filter by read/unread status
  - Filter by subject keywords
- [ ] Implement sorting using `$orderby`
- [ ] Use `$search` for full-text search
- [ ] Combine `$filter` and `$orderby` correctly (properties must appear in both)

### Phase 5: Error Handling & Best Practices

#### 5.1 Exception Handling
- [ ] Handle `ODataError` exceptions
- [ ] Handle `ClientException` for network errors
- [ ] Handle authentication failures
- [ ] Implement retry logic with exponential backoff
- [ ] Handle throttling (429 status code)
- [ ] Log errors with diagnostic information

#### 5.2 Performance Optimization
- [ ] Use `$select` to retrieve only needed properties
- [ ] Use `$top` to control page size (default is 10, max is 1000)
- [ ] Implement efficient pagination
- [ ] Use batch requests for multiple operations
- [ ] Cache user profile and folder structure

#### 5.3 Security Best Practices (Service Principal)
- [ ] Never hardcode credentials (client ID, client secret, tenant ID)
- [ ] Use environment variables or Azure Key Vault for secure configuration
- [ ] Store client secret securely, rotate regularly
- [ ] Use least privilege permissions (e.g., `Mail.ReadBasic.All` instead of `Mail.ReadWrite.All`)
- [ ] Implement application access policies to limit mailbox access to specific users/groups
- [ ] Monitor and audit service principal activity
- [ ] Consider using managed identities if running on Azure
- [ ] Log authentication events for security monitoring

#### 5.4 Monitoring and Diagnostics
- [ ] Log Graph API request/response details
- [ ] Monitor rate limits and throttling
- [ ] Track API usage and quotas
- [ ] Implement health checks

### Phase 6: Testing

#### 6.1 Unit Tests
- [ ] Test Graph client initialization
- [ ] Test message parsing
- [ ] Mock Graph API responses
- [ ] Test error handling

#### 6.2 Integration Tests
- [ ] Test connection to Microsoft Graph
- [ ] Test reading different message types
- [ ] Test sending messages
- [ ] Test error scenarios
- [ ] Test pagination

#### 6.3 End-to-End Tests
- [ ] Test complete flow from authentication to message retrieval
- [ ] Test with different mailbox sizes
- [ ] Test concurrent access
- [ ] Test different authentication flows

## Sample Code Structure

```
src/main/java/
├── com/example/graph/
│   ├── config/
│   │   └── GraphConfig.java
│   ├── auth/
│   │   ├── GraphAuthProvider.java
│   │   └── GraphClientProvider.java
│   ├── mail/
│   │   ├── GraphMailService.java
│   │   ├── MessageReader.java
│   │   ├── MessageSender.java
│   │   └── AttachmentHandler.java
│   ├── models/
│   │   └── MailMessage.java (if custom models needed)
│   └── Main.java
```

## Common Issues & Solutions

### Issue 1: Authentication Failures (Service Principal)
- Verify application permissions are granted with admin consent (required for service principal)
- Ensure correct client ID, tenant ID, and client secret
- Check client secret has not expired
- Verify tenant ID matches the organization
- Confirm application permissions (not delegated) are configured
- Use scope `https://graph.microsoft.com/.default` for client credentials flow

### Issue 2: Permission Errors (Service Principal)
- Ensure appropriate **application** permissions (not delegated)
- Use `Mail.ReadBasic.All` as minimum for reading messages
- Use `Mail.Read.All` for full read access to all mailboxes
- Use `Mail.Send` for sending emails on behalf of any user
- **Admin consent is mandatory** for application permissions
- Consider using application access policies to restrict mailbox access to specific users
- Remember to use `.users().byUserId(userPrincipalName)` not `.me()` when using service principal

### Issue 3: Throttling (429 Errors)
- Implement exponential backoff retry logic
- Respect the `Retry-After` header
- Reduce concurrent requests
- Use batch requests where possible
- Monitor rate limits

### Issue 4: Pagination Issues
- Always check for `@odata.nextLink` in responses
- Use the complete URL from `@odata.nextLink` for next page
- Don't manually manipulate `$skip` values
- Default page size is 10, adjust with `$top`

### Issue 5: Query Errors
- When using `$filter` and `$orderby` together:
  - Properties in `$orderby` must also appear in `$filter`
  - Same order in both parameters
  - Properties in `$orderby` appear first in `$filter`
- Use proper OData syntax for filters

## Advantages of Microsoft Graph over IMAP

1. **Modern API**: RESTful API with better documentation and tooling
2. **Rich Functionality**: Access to calendar, contacts, tasks, not just email
3. **Better Performance**: Optimized queries with `$select`, `$filter`, `$search`
4. **Structured Data**: JSON responses easier to parse than MIME
5. **No Protocol Complexity**: No need to handle IMAP protocol details
6. **Better Error Handling**: Clear HTTP status codes and error messages
7. **Automatic Token Management**: Azure Identity handles refresh automatically
8. **Batch Operations**: Process multiple requests in a single call
9. **Delta Queries**: Efficiently track changes over time
10. **Webhooks**: Subscribe to real-time notifications (change notifications)

## Microsoft Graph Features Not Available in IMAP

- Search across all mailbox content (messages, attachments, etc.)
- Access focused inbox vs other inbox
- Manage mail rules and automatic replies
- Access conversation threads as first-class objects
- Get message importance and flags
- Work with @mentions
- Access linked resources (files in OneDrive referenced in email)
- Integration with Microsoft 365 compliance and security features

## References

- [Microsoft Graph Java Tutorial](https://learn.microsoft.com/en-us/graph/tutorials/java-email)
- [Microsoft Graph SDK for Java](https://learn.microsoft.com/en-us/graph/sdks/sdks-overview)
- [List Messages API](https://learn.microsoft.com/en-us/graph/api/user-list-messages)
- [Send Mail API](https://learn.microsoft.com/en-us/graph/api/user-sendmail)
- [Azure Identity for Java](https://learn.microsoft.com/en-us/java/api/overview/azure/identity-readme)
- [Graph API Query Parameters](https://learn.microsoft.com/en-us/graph/query-parameters)
- [Microsoft Graph Best Practices](https://learn.microsoft.com/en-us/graph/best-practices-concept)
- [Paging in Microsoft Graph](https://learn.microsoft.com/en-us/graph/paging)

## Next Steps

1. Set up Azure AD application with service principal
2. Create client secret and note credentials (client ID, tenant ID, client secret)
3. Configure application permissions (Mail.Read.All, etc.) and grant admin consent
4. Install required dependencies
5. Implement Client Credentials authentication provider
6. Create Graph client with service principal credentials
7. Implement mailbox reading functionality (using `.users().byUserId()`)
8. Add error handling and logging
9. Write tests
10. Deploy and monitor