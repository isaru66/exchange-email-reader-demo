# JavaMail with OAuth2 Authentication - Implementation Plan

## Overview
This plan outlines the implementation of JavaMail with OAuth2 authentication to read mailboxes from Microsoft Exchange/Outlook using IMAP protocol.

## Prerequisites

### 1. Azure AD App Registration
- [ ] Create an Azure AD application in the Azure Portal
- [ ] Configure API permissions:
  - `IMAP.AccessAsApp` (Application permission) - Required for Client Credentials flow
  - Grant admin consent for the application permissions
- [ ] Note the Application (client) ID
- [ ] Note the Directory (tenant) ID
- [ ] Create a client secret and save it securely
- [ ] Note the client secret value (cannot be retrieved later)
- [ ] Ensure the mailbox has been granted access via Exchange Online PowerShell:
  ```powershell
  Add-MailboxPermission -Identity "user@domain.com" -User <ClientId> -AccessRights FullAccess
  ```

### 2. Dependencies
Add the following Maven dependencies to `pom.xml`:
- [ ] `jakarta.mail:jakarta.mail-api:2.1.2`
- [ ] `org.eclipse.angus:angus-mail:2.0.2` (implementation)
- [ ] `com.microsoft.azure:msal4j:1.14.0` (for OAuth2 token acquisition)
- [ ] `org.slf4j:slf4j-api` (logging)

## Implementation Steps

### Phase 1: OAuth2 Token Acquisition

#### 1.1 Create Azure AD Configuration Class
- [ ] Create `AzureAdConfig.java` to store:
  - Client ID
  - Tenant ID
  - Client Secret
  - Authority URL (e.g., `https://login.microsoftonline.com/{tenantId}`)
  - Scope: `https://outlook.office365.com/.default` (for Client Credentials flow)
  - Target mailbox email address

#### 1.2 Implement Token Provider (Client Credentials Flow)
- [ ] Create `OAuth2TokenProvider.java` class
- [ ] Implement method to acquire token using MSAL4J Client Credentials flow:
    ```java
    ConfidentialClientApplication app = ConfidentialClientApplication
        .builder(clientId, ClientCredentialFactory.createFromSecret(clientSecret))
        .authority("https://login.microsoftonline.com/" + tenantId)
        .build();
    
    ClientCredentialParameters parameters = ClientCredentialParameters
        .builder(Collections.singleton("https://outlook.office365.com/.default"))
        .build();
    
    CompletableFuture<IAuthenticationResult> future = app.acquireToken(parameters);
    IAuthenticationResult result = future.get();
    String accessToken = result.accessToken();
    ```
- [ ] Implement token caching to avoid unnecessary token requests
- [ ] Handle token expiration (tokens expire after ~1 hour)
- [ ] Implement automatic token refresh when expired

### Phase 2: JavaMail OAuth2 Integration

#### 2.1 Create OAuth2 Authenticator
- [ ] Create `OAuth2Authenticator.java` implementing `jakarta.mail.Authenticator`
- [ ] Override `getPasswordAuthentication()` method
- [ ] Return `PasswordAuthentication` with:
  - Username: target mailbox email address (the mailbox you want to read)
  - Password: OAuth2 access token from Client Credentials flow

#### 2.2 Configure JavaMail Session
- [ ] Create `ImapMailReader.java` class
- [ ] Configure IMAP properties:
  ```java
  Properties props = new Properties();
  props.put("mail.imap.host", "outlook.office365.com");
  props.put("mail.imap.port", "993");
  props.put("mail.imap.ssl.enable", "true");
  props.put("mail.imap.auth", "true");
  props.put("mail.imap.auth.mechanisms", "XOAUTH2");
  props.put("mail.imap.starttls.enable", "true");
  ```
- [ ] Create `Session` with OAuth2Authenticator
- [ ] Handle connection timeout and socket timeout

### Phase 3: Mailbox Reading Implementation

#### 3.1 Connect to IMAP Store
- [ ] Get IMAP Store from session
- [ ] Connect using OAuth2 credentials:
  ```java
  Store store = session.getStore("imap");
  store.connect("outlook.office365.com", userEmail, accessToken);
  ```

#### 3.2 Read Mailbox Folders
- [ ] List all folders
- [ ] Open INBOX (or specific folder)
- [ ] Set folder mode to READ_ONLY or READ_WRITE

#### 3.3 Retrieve Messages
- [ ] Get message count
- [ ] Fetch messages with pagination
- [ ] Extract message details:
  - Subject
  - From
  - To/CC/BCC
  - Date
  - Body (text/html)
  - Attachments
- [ ] Handle multipart messages
- [ ] Parse MIME content

#### 3.4 Process Messages
- [ ] Implement message filtering (by date, sender, subject, etc.)
- [ ] Mark messages as read/unread
- [ ] Move messages to folders
- [ ] Delete messages (if needed)

### Phase 4: Error Handling & Best Practices

#### 4.1 Exception Handling
- [ ] Handle `MessagingException`
- [ ] Handle `AuthenticationFailedException`
- [ ] Handle token acquisition failures
- [ ] Implement retry logic with exponential backoff
- [ ] Log errors appropriately

#### 4.2 Resource Management
- [ ] Use try-with-resources for Store and Folder
- [ ] Properly close connections
- [ ] Implement connection pooling (if needed)

#### 4.3 Security
- [ ] Never hardcode credentials
- [ ] Use environment variables or secure configuration
- [ ] Store tokens securely (encrypted if persisted)
- [ ] Implement token caching with expiration

#### 4.4 Performance Optimization
- [ ] Fetch messages in batches
- [ ] Use fetch profiles to retrieve only needed headers
- [ ] Implement parallel processing for large mailboxes
- [ ] Cache folder structure

### Phase 5: Testing

#### 5.1 Unit Tests
- [ ] Test OAuth2 token acquisition
- [ ] Test token refresh mechanism
- [ ] Mock JavaMail components

#### 5.2 Integration Tests
- [ ] Test connection to real IMAP server
- [ ] Test reading different message types
- [ ] Test error scenarios
- [ ] Test with expired tokens

#### 5.3 End-to-End Tests
- [ ] Test complete flow from authentication to message retrieval
- [ ] Test with different mailbox sizes
- [ ] Test concurrent access

## Sample Code Structure

```
src/main/java/
├── com/example/imap/
│   ├── config/
│   │   └── AzureAdConfig.java
│   ├── auth/
│   │   ├── OAuth2TokenProvider.java
│   │   └── OAuth2Authenticator.java
│   ├── mail/
│   │   ├── ImapMailReader.java
│   │   ├── MessageProcessor.java
│   │   └── AttachmentHandler.java
│   └── Main.java
```

## Common Issues & Solutions

### Issue 1: Authentication Failures
- Verify `IMAP.AccessAsApp` application permission is granted with admin consent
- Ensure IMAP is enabled for the target mailbox
- Verify the service principal has been granted mailbox access via Exchange PowerShell
- Check token scope is `https://outlook.office365.com/.default`
- Verify client ID and client secret are correct
- Confirm tenant ID is accurate

### Issue 2: Token Expiration
- Implement token refresh before expiration (tokens expire after ~1 hour)
- Client Credentials flow doesn't use refresh tokens - acquire new tokens as needed
- Cache tokens and reuse until expiration to avoid rate limiting

### Issue 3: Connection Timeouts
- Increase connection timeout values
- Check network connectivity
- Verify firewall rules allow IMAP (port 993)

### Issue 4: XOAUTH2 Not Supported
- Ensure using latest JavaMail version
- Verify `mail.imap.auth.mechanisms` is set to `XOAUTH2`
- Check server supports XOAUTH2

## References

- [JavaMail API Documentation](https://eclipse-ee4j.github.io/mail/)
- [MSAL4J Documentation](https://learn.microsoft.com/azure/active-directory/develop/msal-overview)
- [Microsoft OAuth2 for IMAP](https://learn.microsoft.com/exchange/client-developer/legacy-protocols/how-to-authenticate-an-imap-pop-smtp-application-by-using-oauth)
- [Azure AD App Registration](https://learn.microsoft.com/azure/active-directory/develop/quickstart-register-app)

## Next Steps

1. Set up Azure AD application
2. Install required dependencies
3. Implement OAuth2 token provider
4. Create JavaMail configuration
5. Implement mailbox reading functionality
6. Add error handling and logging
7. Write tests
8. Deploy and monitor