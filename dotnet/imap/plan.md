# Exchange Online IMAP with OAuth2 Implementation Plan (.NET 9 / C#)

## Overview
This plan outlines the implementation of a .NET 9 application to read Exchange Online emails using IMAP protocol with OAuth2 authentication via Azure AD Service Principal (client credentials flow).

## Prerequisites

### Azure AD Configuration
1. **Register Azure AD Application**
   - Navigate to Azure Portal → Azure Active Directory → App Registrations
   - Create new application registration
   - Note the `Client ID` and `Tenant ID`
   - Generate a `Client Secret` under Certificates & Secrets

2. **Configure API Permissions**
   - Add **Application Permission**: `Office365 Exchange.ManageAsApp`
   - Grant admin consent for the tenant
   - Note: `Mail.Read` or `Mail.ReadWrite` alone won't work for service principals

3. **Configure Exchange Online**
   - Assign the service principal access to specific mailboxes using PowerShell:
   ```powershell
   New-ServicePrincipal -AppId <CLIENT_ID> -ServiceId <OBJECT_ID> -DisplayName "IMAP App"
   Add-MailboxPermission -Identity "user@domain.com" -User <SERVICE_PRINCIPAL_ID> -AccessRights FullAccess
   ```
   - Or use Exchange Application Access Policy to limit access scope

4. **Enable IMAP on Mailbox**
   - Ensure IMAP is enabled for the target mailbox
   - Set `outlook.office365.com` as IMAP server, port `993` (SSL/TLS)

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
    "Scope": "https://outlook.office365.com/.default"
  },
  "Imap": {
    "Server": "outlook.office365.com",
    "Port": 993,
    "UseSsl": true,
    "MailboxEmail": "mailbox@yourdomain.com"
  }
}
```

**File**: `Config/AzureAdConfig.cs`
- Properties: TenantId, ClientId, ClientSecret, Scope

**File**: `Config/ImapConfig.cs`
- Properties: Server, Port, UseSsl, MailboxEmail

### 2. OAuth2 Token Provider
**File**: `Auth/OAuth2TokenProvider.cs`

**Responsibilities**:
- Acquire OAuth2 access token using client credentials flow
- Use Microsoft Authentication Library (MSAL.NET)
- Implement token caching and refresh logic
- Return token in format required by IMAP XOAUTH2

**Key Methods**:
- `GetAccessTokenAsync()` - Acquires token from Azure AD
- `GetBase64EncodedToken()` - Formats token for IMAP authentication

**Token Format for IMAP**:
```
user=mailbox@domain.com^Aauth=Bearer <access_token>^A^A
```
(where ^A is ASCII character 1)

### 3. IMAP Authentication Handler
**File**: `Auth/ImapOAuth2Authenticator.cs`

**Responsibilities**:
- Handle SASL XOAUTH2 authentication mechanism
- Integrate with MailKit's authentication flow
- Handle authentication failures and retries

**Key Methods**:
- `AuthenticateAsync(ImapClient client)` - Performs OAuth2 authentication

### 4. IMAP Mail Reader
**File**: `Mail/ImapMailReader.cs`

**Responsibilities**:
- Connect to Exchange Online IMAP server
- Authenticate using OAuth2
- Read and process emails from mailbox
- Handle connection lifecycle

**Key Methods**:
- `ConnectAsync()` - Establish IMAP connection with SSL
- `AuthenticateAsync()` - Authenticate with OAuth2
- `GetFoldersAsync()` - List available folders
- `ReadMessagesAsync(folder, count)` - Read messages from folder
- `DisconnectAsync()` - Clean disconnect

### 5. Message Processor
**File**: `Mail/MessageProcessor.cs`

**Responsibilities**:
- Parse email messages
- Extract metadata (from, to, subject, date)
- Handle attachments
- Process HTML/plain text bodies

**Key Methods**:
- `ProcessMessage(MimeMessage message)` - Extract and display message details
- `SaveAttachments(MimeMessage message, string directory)` - Save attachments
- `GetTextBody(MimeMessage message)` - Extract plain text
- `GetHtmlBody(MimeMessage message)` - Extract HTML content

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
<PackageReference Include="MailKit" Version="4.8.0" />
<PackageReference Include="MimeKit" Version="4.8.0" />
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
   dotnet new console -n ExchangeImapReader -f net9.0
   ```

2. Add required NuGet packages

3. Create folder structure:
   - `/Config` - Configuration classes
   - `/Auth` - Authentication logic
   - `/Mail` - IMAP and message processing
   - `/Models` - DTOs and data models (optional)

4. Create `appsettings.json` with configuration structure

### Phase 2: Configuration Infrastructure
1. Implement `AzureAdConfig.cs` class
2. Implement `ImapConfig.cs` class
3. Setup configuration binding in `Program.cs`
4. Implement configuration validation

### Phase 3: OAuth2 Authentication
1. Implement `OAuth2TokenProvider.cs`
   - Use `ConfidentialClientApplicationBuilder` from MSAL
   - Configure authority: `https://login.microsoftonline.com/{tenantId}`
   - Request scope: `https://outlook.office365.com/.default`
   - Implement token acquisition with error handling
   - Format token for IMAP XOAUTH2 (Base64 encode the SASL format)

2. Test token acquisition independently
   - Verify token can be acquired
   - Validate token contains correct scopes
   - Check token expiration handling

### Phase 4: IMAP Connection & Authentication
1. Implement `ImapOAuth2Authenticator.cs`
   - Create method to authenticate ImapClient with OAuth2
   - Handle SASL XOAUTH2 mechanism

2. Implement `ImapMailReader.cs`
   - Connect to `outlook.office365.com:993` with SSL
   - Integrate OAuth2 authenticator
   - Implement basic connection test
   - Add connection pooling/retry logic

3. Test IMAP connection
   - Verify SSL/TLS connection
   - Test OAuth2 authentication succeeds
   - Verify folder access

### Phase 5: Email Reading Functionality
1. Extend `ImapMailReader.cs`
   - Implement folder enumeration
   - Implement message reading from INBOX
   - Add search/filter capabilities
   - Implement paging for large mailboxes

2. Implement `MessageProcessor.cs`
   - Parse MimeMessage objects
   - Extract and display message headers
   - Extract body content (text/HTML)
   - Handle multipart messages
   - Extract attachment metadata

3. Add message operations
   - Mark messages as read/unread
   - Move messages between folders
   - Delete messages (if required)

### Phase 6: Error Handling & Resilience
1. Implement comprehensive error handling
   - Network connectivity issues
   - Authentication failures (token expiration)
   - IMAP protocol errors
   - Mailbox permission issues

2. Add retry logic with exponential backoff
   - For transient failures
   - For rate limiting

3. Implement logging
   - Configure structured logging
   - Log authentication attempts
   - Log IMAP operations
   - Log errors with context

### Phase 7: Testing & Validation
1. Unit testing
   - Test configuration loading
   - Test token formatting
   - Test message parsing

2. Integration testing
   - Test OAuth2 flow end-to-end
   - Test IMAP connection and authentication
   - Test reading from various folders
   - Test with different message types

3. Performance testing
   - Test with large mailboxes
   - Verify connection pooling
   - Check memory usage with attachments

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

### OAuth2 Token Acquisition (MSAL)
```csharp
var app = ConfidentialClientApplicationBuilder
    .Create(clientId)
    .WithClientSecret(clientSecret)
    .WithAuthority(new Uri($"https://login.microsoftonline.com/{tenantId}"))
    .Build();

var result = await app
    .AcquireTokenForClient(new[] { "https://outlook.office365.com/.default" })
    .ExecuteAsync();

return result.AccessToken;
```

### IMAP XOAUTH2 Authentication Format
```csharp
// Format: user=<email>^Aauth=Bearer <token>^A^A
// where ^A is \x01 (ASCII 1)
var authString = $"user={mailbox}\x01auth=Bearer {accessToken}\x01\x01";
var encodedAuth = Convert.ToBase64String(Encoding.UTF8.GetBytes(authString));
```

### MailKit IMAP Connection
```csharp
using var client = new ImapClient();
await client.ConnectAsync("outlook.office365.com", 993, SecureSocketOptions.SslOnConnect);

var oauth2 = new SaslMechanismOAuth2(mailboxEmail, accessToken);
await client.AuthenticateAsync(oauth2);

await client.Inbox.OpenAsync(FolderAccess.ReadOnly);
var messages = await client.Inbox.FetchAsync(0, -1, MessageSummaryItems.Envelope);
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
   - Use least privilege principle
   - Limit service principal to specific mailboxes
   - Use Application Access Policies
   - Audit access regularly

4. **Network Security**
   - Always use SSL/TLS for IMAP (port 993)
   - Validate server certificates
   - Consider IP restrictions

## Common Issues & Troubleshooting

### Authentication Failures
- **AADSTS700016**: Ensure service principal has correct permissions
- **Application not found**: Verify Client ID and Tenant ID
- **Unauthorized**: Check mailbox permissions for service principal

### IMAP Connection Issues
- **Connection timeout**: Verify network connectivity and firewall rules
- **SSL/TLS errors**: Ensure using port 993 with SSL
- **Authentication failed**: Verify OAuth2 token format and validity

### Permission Issues
- **IMAP not enabled**: Enable IMAP on mailbox
- **Access denied**: Verify service principal has mailbox permissions
- **Cannot access folder**: Check folder permissions

## Performance Optimization

1. **Connection Management**
   - Reuse IMAP connections
   - Implement connection pooling
   - Handle connection idle timeout

2. **Message Retrieval**
   - Use paging for large mailboxes
   - Fetch only required headers initially
   - Download full messages on demand
   - Cache frequently accessed data

3. **Token Management**
   - Cache tokens until expiration
   - Implement proactive refresh
   - Reuse MSAL token cache

## Next Steps After Implementation

1. Add support for sending emails (SMTP with OAuth2)
2. Implement real-time monitoring with IDLE command
3. Add support for multiple mailboxes
4. Create web API wrapper
5. Add message queuing for processing
6. Implement change notifications via webhooks (Graph API)

## References

- [OAuth 2.0 and IMAP, POP, SMTP AUTH](https://learn.microsoft.com/exchange/client-developer/legacy-protocols/how-to-authenticate-an-imap-pop-smtp-application-by-using-oauth)
- [MailKit Documentation](https://github.com/jstedfast/MailKit)
- [MSAL.NET Documentation](https://learn.microsoft.com/entra/identity-platform/msal-overview)
- [Exchange Application Permissions](https://learn.microsoft.com/graph/auth-v2-service)
