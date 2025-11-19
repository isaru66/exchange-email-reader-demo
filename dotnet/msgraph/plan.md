# Exchange Online with Microsoft Graph API Implementation Plan (.NET 9 / C#)

## Overview
This plan outlines the implementation of a .NET 9 application to read Exchange Online emails using Microsoft Graph API with OAuth2 authentication via Azure AD Service Principal (client credentials flow).

## Prerequisites

### Azure AD Configuration
1. **Register Azure AD Application**
   - Navigate to Azure Portal → Azure Active Directory → App Registrations
   - Create new application registration
   - Note the `Client ID` and `Tenant ID`
   - Generate a `Client Secret` under Certificates & Secrets

2. **Configure API Permissions**
   - Add **Application Permission**: `Mail.Read` (or `Mail.ReadWrite` for full access)
   - Optionally add `User.Read.All` if you need to query user information
   - Grant admin consent for the tenant
   - Note: Application permissions allow the app to access all mailboxes in the organization

3. **Configure Exchange Online Access**
   - To limit access to specific mailboxes, configure Application Access Policy:
   ```powershell
   # Connect to Exchange Online PowerShell
   Connect-ExchangeOnline
   
   # Create an application access policy to restrict the app to specific mailboxes
   New-ApplicationAccessPolicy -AppId <CLIENT_ID> -PolicyScopeGroupId <SECURITY_GROUP_ID> -AccessRight RestrictAccess -Description "Restrict Graph API access to specific mailboxes"
   
   # Test the policy
   Test-ApplicationAccessPolicy -Identity "user@domain.com" -AppId <CLIENT_ID>
   ```
   - Without this policy, the app can access ALL mailboxes in the tenant

### Development Environment
- .NET 9 SDK installed
- Visual Studio 2022 or VS Code
- NuGet package access

## Architecture Components

### 1. Configuration Management
**File**: `appsettings.json`
```json
{
  "AzureAd": {
    "TenantId": "your-tenant-id",
    "ClientId": "your-client-id",
    "ClientSecret": "your-client-secret",
    "Scopes": [ "https://graph.microsoft.com/.default" ]
  },
  "Graph": {
    "MailboxEmail": "mailbox@yourdomain.com",
    "MaxResults": 50
  }
}
```

**File**: `Config/AzureAdConfig.cs`
- Properties: TenantId, ClientId, ClientSecret, Scopes

**File**: `Config/GraphConfig.cs`
- Properties: MailboxEmail, MaxResults

### 2. OAuth2 Token Provider
**File**: `Auth/GraphTokenProvider.cs`

**Responsibilities**:
- Acquire OAuth2 access token using client credentials flow
- Use Microsoft Authentication Library (MSAL.NET)
- Implement token caching and refresh logic
- Return token for Microsoft Graph API calls

**Key Methods**:
- `GetAccessTokenAsync()` - Acquires token from Azure AD with Graph API scopes
- Token is automatically managed by Microsoft Graph SDK

### 3. Graph Client Factory
**File**: `Auth/GraphClientFactory.cs`

**Responsibilities**:
- Create authenticated GraphServiceClient instances
- Configure client credentials authentication provider
- Handle client lifecycle and disposal

**Key Methods**:
- `CreateClient()` - Creates authenticated GraphServiceClient
- Uses ClientSecretCredential from Azure.Identity

### 4. Graph Mail Reader
**File**: `Mail/GraphMailReader.cs`

**Responsibilities**:
- Read emails using Microsoft Graph API
- Access mailboxes using application permissions
- Query mail folders and messages
- Handle pagination for large result sets

**Key Methods**:
- `GetMailFoldersAsync(string userEmail)` - List mail folders for a user
- `GetMessagesAsync(string userEmail, string folderId, int maxResults)` - Read messages from folder
- `GetMessageDetailsAsync(string userEmail, string messageId)` - Get full message with body
- `GetAttachmentsAsync(string userEmail, string messageId)` - Retrieve message attachments
- `SearchMessagesAsync(string userEmail, string filter)` - Search messages with OData filters

### 5. Message Processor
**File**: `Mail/MessageProcessor.cs`

**Responsibilities**:
- Process Graph API message objects
- Extract metadata (from, to, subject, date, importance)
- Handle attachments
- Display message bodies (HTML/plain text)

**Key Methods**:
- `ProcessMessage(Message message)` - Extract and display message details
- `DisplayMessageSummary(Message message)` - Show message overview
- `GetMessageBody(Message message)` - Extract body content
- `DownloadAttachment(string userEmail, string messageId, string attachmentId, string filePath)` - Save attachments

### 6. Main Application
**File**: `Program.cs`

**Responsibilities**:
- Application entry point
- Configuration loading
- Dependency injection setup
- Orchestrate mail reading workflow
- Error handling and logging

## Required NuGet Packages

```xml
<PackageReference Include="Microsoft.Graph" Version="5.56.0" />
<PackageReference Include="Azure.Identity" Version="1.12.0" />
<PackageReference Include="Microsoft.Identity.Client" Version="4.65.0" />
<PackageReference Include="Microsoft.Extensions.Configuration" Version="9.0.0" />
<PackageReference Include="Microsoft.Extensions.Configuration.Json" Version="9.0.0" />
<PackageReference Include="Microsoft.Extensions.Configuration.Binder" Version="9.0.0" />
<PackageReference Include="Microsoft.Extensions.DependencyInjection" Version="9.0.0" />
<PackageReference Include="Microsoft.Extensions.Logging" Version="9.0.0" />
<PackageReference Include="Microsoft.Extensions.Logging.Console" Version="9.0.0" />
```

## Implementation Steps

### Phase 1: Project Setup
1. Create new .NET 9 console application
   ```bash
   dotnet new console -n ExchangeGraphReader -f net9.0
   ```

2. Add required NuGet packages

3. Create folder structure:
   - `/Config` - Configuration classes
   - `/Auth` - Authentication logic
   - `/Mail` - Graph API and message processing
   - `/Models` - DTOs and data models (optional)

4. Create `appsettings.json` with configuration structure

### Phase 2: Configuration Infrastructure
1. Implement `AzureAdConfig.cs` class
2. Implement `GraphConfig.cs` class
3. Setup configuration binding in `Program.cs`
4. Implement configuration validation

### Phase 3: OAuth2 Authentication
1. Implement `GraphTokenProvider.cs`
   - Use `ClientSecretCredential` from Azure.Identity
   - Configure authority: `https://login.microsoftonline.com/{tenantId}`
   - Request scope: `https://graph.microsoft.com/.default`
   - Implement token acquisition with error handling

2. Implement `GraphClientFactory.cs`
   - Create `GraphServiceClient` with client credentials authentication
   - Configure retry policies and timeouts
   - Handle token caching automatically via SDK

3. Test authentication independently
   - Verify token can be acquired
   - Validate token contains correct scopes
   - Test GraphServiceClient creation

### Phase 4: Graph API Client Setup
1. Implement `GraphClientFactory.cs`
   - Create authenticated GraphServiceClient
   - Configure with ClientSecretCredential
   - Set up proper error handling

2. Implement basic connectivity test
   - Test accessing user mailbox
   - Verify application permissions are working
   - Test folder access

3. Implement error handling for Graph API calls
   - Handle authentication errors
   - Handle insufficient permissions
   - Handle rate limiting (throttling)

### Phase 5: Email Reading Functionality
1. Implement `GraphMailReader.cs`
   - Implement folder enumeration via Graph API
   - Implement message reading from mailbox
   - Add OData filter capabilities for searching
   - Implement pagination using `$top`, `$skip`, and `@odata.nextLink`
   - Add support for selecting specific fields with `$select`

2. Implement `MessageProcessor.cs`
   - Process Graph API Message objects
   - Extract and display message headers
   - Extract body content (text/HTML)
   - Handle different body content types
   - Extract attachment metadata

3. Add message operations
   - Mark messages as read/unread (PATCH request)
   - Move messages between folders
   - Delete messages (if required)
   - Download attachments

### Phase 6: Error Handling & Resilience
1. Implement comprehensive error handling
   - Network connectivity issues
   - Authentication failures (token expiration)
   - Graph API errors (4xx, 5xx status codes)
   - Insufficient permissions (403 Forbidden)
   - Throttling (429 Too Many Requests)
   - Mailbox not found errors

2. Add retry logic with exponential backoff
   - For transient failures (5xx errors)
   - For rate limiting (respect Retry-After header)
   - Built-in retry via Graph SDK configuration

3. Implement logging
   - Configure structured logging
   - Log authentication attempts
   - Log Graph API operations and response times
   - Log errors with request IDs for troubleshooting

### Phase 7: Testing & Validation
1. Unit testing
   - Test configuration loading
   - Test message parsing
   - Mock Graph API responses

2. Integration testing
   - Test OAuth2 flow end-to-end
   - Test Graph API authentication
   - Test reading from various folders
   - Test with different message types
   - Test pagination with large result sets
   - Test filter and search queries

3. Performance testing
   - Test with large mailboxes
   - Verify pagination performance
   - Test throttling handling
   - Monitor memory usage

### Phase 8: Documentation & Deployment
1. Create README.md
   - Setup instructions
   - Configuration guide
   - Azure AD setup steps
   - Troubleshooting guide

2. Create deployment scripts
   - Environment variable setup
   - Configuration file templates
   - Azure AD permission script

3. Add code comments and XML documentation

## Key Implementation Details

### OAuth2 Token Acquisition with Azure.Identity
```csharp
using Azure.Identity;
using Microsoft.Graph;

var credential = new ClientSecretCredential(
    tenantId,
    clientId,
    clientSecret
);

var graphClient = new GraphServiceClient(credential);
```

### Reading Messages from a Mailbox
```csharp
// Get messages from Inbox
var messages = await graphClient.Users[userEmail]
    .Messages
    .GetAsync(requestConfig =>
    {
        requestConfig.QueryParameters.Top = 50;
        requestConfig.QueryParameters.Select = new[] { "subject", "from", "receivedDateTime", "bodyPreview" };
        requestConfig.QueryParameters.Orderby = new[] { "receivedDateTime DESC" };
    });

// Iterate through messages
foreach (var message in messages.Value)
{
    Console.WriteLine($"Subject: {message.Subject}");
    Console.WriteLine($"From: {message.From?.EmailAddress?.Address}");
    Console.WriteLine($"Received: {message.ReceivedDateTime}");
}
```

### Filtering and Searching Messages
```csharp
// Search with OData filter
var filteredMessages = await graphClient.Users[userEmail]
    .Messages
    .GetAsync(requestConfig =>
    {
        requestConfig.QueryParameters.Filter = "isRead eq false";
        requestConfig.QueryParameters.Top = 25;
    });

// Search by text
var searchResults = await graphClient.Users[userEmail]
    .Messages
    .GetAsync(requestConfig =>
    {
        requestConfig.QueryParameters.Search = "\"subject:important\"";
    });
```

### Handling Pagination
```csharp
var allMessages = new List<Message>();
var messages = await graphClient.Users[userEmail].Messages.GetAsync();

while (messages?.Value?.Count > 0)
{
    allMessages.AddRange(messages.Value);
    
    // Check if there's a next page
    if (messages.OdataNextLink != null)
    {
        messages = await graphClient.Users[userEmail]
            .Messages
            .WithUrl(messages.OdataNextLink)
            .GetAsync();
    }
    else
    {
        break;
    }
}
```

## Security Considerations

1. **Secret Management**
   - Never commit secrets to source control
   - Use Azure Key Vault for production
   - Use environment variables or user secrets for development
   - Implement secret rotation

2. **Token Security**
   - Store tokens securely in memory
   - Don't log access tokens
   - Implement token expiration handling
   - Clear tokens on application exit

3. **Mailbox Access**
   - Use least privilege principle (Mail.Read vs Mail.ReadWrite)
   - Limit service principal to specific mailboxes using Application Access Policy
   - Regularly audit access and permissions
   - Consider using managed identities in Azure instead of client secrets

4. **API Security**
   - Always use HTTPS for Graph API calls (enforced by SDK)
   - Validate SSL certificates
   - Consider IP restrictions in Azure AD Conditional Access
   - Monitor API usage for anomalies

## Common Issues & Troubleshooting

### Authentication Failures
- **AADSTS700016**: Ensure service principal has correct API permissions (Mail.Read)
- **Application not found**: Verify Client ID and Tenant ID
- **Unauthorized (401)**: Check that admin consent was granted for application permissions
- **Forbidden (403)**: Verify mailbox access policy or check if user exists

### Graph API Issues
- **ErrorAccessDenied**: Application doesn't have permission to access the mailbox
- **ErrorMailboxNotFound**: User email address is incorrect or mailbox doesn't exist
- **ResourceNotFound**: Folder ID or Message ID is invalid
- **Throttling (429)**: Too many requests - implement retry with Retry-After header

### Permission Issues
- **Insufficient privileges**: Ensure Mail.Read or Mail.ReadWrite is granted
- **Cannot access specific mailbox**: Check Application Access Policy restrictions
- **Cannot access folder**: Verify folder exists and app has proper permissions

## Performance Optimization

1. **API Request Optimization**
   - Use `$select` to retrieve only needed fields
   - Use `$top` and pagination to limit result sets
   - Batch multiple requests when possible
   - Use `$expand` carefully (can increase response size)

2. **Message Retrieval**
   - Fetch message list with minimal fields first
   - Load full message body on demand
   - Download attachments only when needed
   - Use delta queries for incremental sync
   - Cache frequently accessed data

3. **Token Management**
   - Tokens are automatically cached by Azure.Identity
   - ClientSecretCredential handles token refresh
   - Reuse GraphServiceClient instances when possible

## Next Steps After Implementation

1. Add support for sending emails via Graph API
2. Implement webhooks/change notifications for real-time updates
3. Add support for multiple mailboxes
4. Implement delta query for efficient synchronization
5. Create web API wrapper for the functionality
6. Add message queuing for processing
7. Implement calendar and contacts access
8. Add support for shared mailboxes and distribution lists

## References

- [Microsoft Graph Mail API](https://learn.microsoft.com/graph/api/resources/mail-api-overview)
- [Microsoft Graph SDK for .NET](https://learn.microsoft.com/graph/sdks/sdks-overview)
- [Azure.Identity Documentation](https://learn.microsoft.com/dotnet/api/overview/azure/identity-readme)
- [Application Permissions](https://learn.microsoft.com/graph/auth-v2-service)
- [OData Query Parameters](https://learn.microsoft.com/graph/query-parameters)
- [Graph API Error Codes](https://learn.microsoft.com/graph/errors)
- [Throttling Guidance](https://learn.microsoft.com/graph/throttling)
