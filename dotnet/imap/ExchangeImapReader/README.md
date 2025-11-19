# Exchange Online IMAP Reader with OAuth2 (.NET 9)

This application demonstrates how to read emails from Exchange Online using IMAP protocol with OAuth2 authentication via Azure AD Service Principal (client credentials flow).

## Features

- ✅ OAuth2 authentication using Azure AD Service Principal (Client ID + Client Secret)
- ✅ IMAP connection to Exchange Online (outlook.office365.com)
- ✅ Read emails from mailbox folders
- ✅ Display message details (subject, from, to, date, body)
- ✅ List and save attachments
- ✅ Search messages with filters
- ✅ Comprehensive logging and error handling
- ✅ Built with .NET 9 and dependency injection

## Prerequisites

### Azure AD Configuration

1. **Register an Azure AD Application**
   - Go to [Azure Portal](https://portal.azure.com) → Azure Active Directory → App Registrations
   - Click "New registration"
   - Enter a name (e.g., "Exchange IMAP Reader")
   - Select "Accounts in this organizational directory only"
   - Click "Register"
   - **Copy the Application (client) ID and Directory (tenant) ID**

2. **Create a Client Secret**
   - In your app registration, go to "Certificates & secrets"
   - Click "New client secret"
   - Add a description and set expiration
   - Click "Add"
   - **Copy the secret value immediately** (you won't be able to see it again)

3. **Configure API Permissions**
   - Go to "API permissions"
   - Click "Add a permission" → "APIs my organization uses"
   - Search for "Office 365 Exchange Online" or use Application ID: `00000002-0000-0ff1-ce00-000000000000`
   - Select "Application permissions"
   - Add: `Exchange.ManageAsApp`
   - Click "Grant admin consent for [Your Tenant]"

4. **Configure Exchange Online Access**

   You need to grant the service principal access to specific mailboxes. Connect to Exchange Online PowerShell:

   ```powershell
   # Install Exchange Online Management module (if not already installed)
   Install-Module -Name ExchangeOnlineManagement -Force

   # Connect to Exchange Online
   Connect-ExchangeOnline -UserPrincipalName admin@yourdomain.com

   # Get your service principal's Object ID from Azure AD
   # Go to Azure Portal → Enterprise Applications → Find your app → Copy Object ID

   # Create a new service principal (if not exists)
   New-ServicePrincipal -AppId <YOUR-CLIENT-ID> -ServiceId <OBJECT-ID>

   # Grant mailbox access
   Add-MailboxPermission -Identity "mailbox@yourdomain.com" -User <OBJECT-ID> -AccessRights FullAccess

   # Or use Application Access Policy to limit scope (recommended for production)
   New-ApplicationAccessPolicy -AppId <YOUR-CLIENT-ID> -PolicyScopeGroupId security-group@yourdomain.com -AccessRight RestrictAccess -Description "Restrict IMAP access to specific mailboxes"
   ```

5. **Enable IMAP on the Mailbox**

   ```powershell
   # Verify IMAP is enabled
   Get-CASMailbox -Identity "mailbox@yourdomain.com" | Format-List ImapEnabled

   # Enable IMAP if disabled
   Set-CASMailbox -Identity "mailbox@yourdomain.com" -ImapEnabled $true
   ```

## Installation

### 1. Clone or Download the Project

```bash
cd c:\DEV\msexchange-imap-msgraph-demo\dotnet\imap\ExchangeImapReader
```

### 2. Configure Application Settings

Edit `appsettings.json` with your Azure AD and mailbox details:

```json
{
  "AzureAd": {
    "TenantId": "your-tenant-id-here",
    "ClientId": "your-client-id-here",
    "ClientSecret": "your-client-secret-here",
    "Scope": "https://outlook.office365.com/.default"
  },
  "Imap": {
    "Server": "outlook.office365.com",
    "Port": 993,
    "UseSsl": true,
    "MailboxEmail": "mailbox@yourdomain.com",
    "TimeoutSeconds": 30
  }
}
```

**Important:** Never commit `appsettings.json` with actual secrets to source control!

### 3. Restore and Build

```powershell
dotnet restore
dotnet build
```

## Usage

### Run the Application

```powershell
dotnet run
```

### Using Environment Variables (Recommended for Production)

Instead of storing secrets in `appsettings.json`, use environment variables:

```powershell
$env:AzureAd__TenantId = "your-tenant-id"
$env:AzureAd__ClientId = "your-client-id"
$env:AzureAd__ClientSecret = "your-client-secret"
$env:Imap__MailboxEmail = "mailbox@yourdomain.com"

dotnet run
```

Or create a `set-env.ps1` script:

```powershell
# set-env.ps1
$env:AzureAd__TenantId = "your-tenant-id"
$env:AzureAd__ClientId = "your-client-id"
$env:AzureAd__ClientSecret = "your-client-secret"
$env:Imap__MailboxEmail = "mailbox@yourdomain.com"

Write-Host "Environment variables set successfully!" -ForegroundColor Green
```

Then run:

```powershell
.\set-env.ps1
dotnet run
```

## Project Structure

```
ExchangeImapReader/
├── Config/
│   ├── AzureAdConfig.cs          # Azure AD configuration model
│   └── ImapConfig.cs              # IMAP configuration model
├── Auth/
│   ├── OAuth2TokenProvider.cs     # Handles token acquisition from Azure AD
│   └── ImapOAuth2Authenticator.cs # Authenticates IMAP with OAuth2
├── Mail/
│   ├── ImapMailReader.cs          # IMAP connection and email reading
│   └── MessageProcessor.cs        # Email message parsing and display
├── Program.cs                     # Main application entry point
├── appsettings.json              # Configuration file
└── ExchangeImapReader.csproj     # Project file
```

## Key Technologies

- **MailKit 4.8.0** - IMAP client library
- **MimeKit 4.8.0** - Email message parsing
- **Microsoft.Identity.Client 4.65.0** - MSAL for OAuth2 authentication
- **Microsoft.Extensions.*** - Configuration, DI, and Logging

## How It Works

1. **Configuration Loading**
   - Loads settings from `appsettings.json` and environment variables
   - Validates required configuration values

2. **OAuth2 Token Acquisition**
   - Uses MSAL.NET to acquire access token via client credentials flow
   - Token endpoint: `https://login.microsoftonline.com/{tenantId}/oauth2/v2.0/token`
   - Scope: `https://outlook.office365.com/.default`

3. **IMAP Authentication**
   - Connects to `outlook.office365.com:993` with SSL/TLS
   - Authenticates using SASL XOAUTH2 mechanism
   - Token format: `user={email}\x01auth=Bearer {token}\x01\x01` (Base64 encoded)

4. **Email Reading**
   - Lists mailbox folders
   - Reads messages from INBOX (or specified folder)
   - Parses message headers, body, and attachments
   - Displays message summary and details

## Troubleshooting

### Authentication Errors

**Error: AADSTS700016** - Application not found
- Verify `TenantId` and `ClientId` are correct
- Ensure app registration exists in Azure AD

**Error: AADSTS7000215** - Invalid client secret
- Verify `ClientSecret` is correct
- Check if secret has expired

**Error: Unauthorized / Authentication failed**
- Verify service principal has `Exchange.ManageAsApp` permission
- Verify admin consent was granted
- Check if service principal has mailbox access rights

### IMAP Connection Issues

**Error: Connection timeout**
- Verify network connectivity
- Check firewall rules allow outbound connections on port 993
- Ensure using correct IMAP server: `outlook.office365.com`

**Error: No such folder**
- IMAP is not enabled on the mailbox
- Run: `Set-CASMailbox -Identity "mailbox@yourdomain.com" -ImapEnabled $true`

### Permission Issues

**Error: Mailbox access denied**
- Service principal doesn't have mailbox permissions
- Run: `Add-MailboxPermission -Identity "mailbox@yourdomain.com" -User <OBJECT-ID> -AccessRights FullAccess`

**Error: Cannot list folders**
- Insufficient permissions
- Verify `Exchange.ManageAsApp` permission is granted

## Security Best Practices

1. **Never commit secrets to source control**
   - Use `.gitignore` to exclude `appsettings.json`
   - Use environment variables or Azure Key Vault

2. **Rotate client secrets regularly**
   - Set expiration on secrets
   - Update application before expiration

3. **Use Application Access Policies**
   - Limit service principal access to specific mailboxes
   - Use security groups to manage access scope

4. **Monitor and audit**
   - Enable Azure AD sign-in logs
   - Monitor mailbox access logs
   - Set up alerts for suspicious activity

5. **Use least privilege**
   - Only grant necessary permissions
   - Use read-only access when possible

## Advanced Usage

### Reading from Specific Folders

Modify `Application.RunAsync()` in `Program.cs`:

```csharp
var messages = await _mailReader.ReadMessagesFromFolderAsync("Sent Items", maxMessages: 10);
```

### Searching Messages

```csharp
var searchQuery = SearchQuery.SubjectContains("Invoice")
    .And(SearchQuery.SentSince(DateTime.Now.AddDays(-7)));

var messages = await _mailReader.SearchMessagesAsync("INBOX", searchQuery, maxResults: 50);
```

### Saving Attachments

```csharp
foreach (var message in messages)
{
    var attachmentsDir = Path.Combine("Attachments", message.MessageId);
    await _messageProcessor.SaveAttachmentsAsync(message, attachmentsDir);
}
```

## References

- [OAuth 2.0 and IMAP, POP, SMTP AUTH in Exchange Online](https://learn.microsoft.com/exchange/client-developer/legacy-protocols/how-to-authenticate-an-imap-pop-smtp-application-by-using-oauth)
- [MailKit Documentation](https://github.com/jstedfast/MailKit)
- [MSAL.NET Documentation](https://learn.microsoft.com/entra/identity-platform/msal-overview)
- [Exchange Online Application Permissions](https://learn.microsoft.com/graph/auth-v2-service)

## License

This is a demonstration project for educational purposes.

## Support

For issues or questions:
1. Check the troubleshooting section above
2. Review Azure AD app registration and permissions
3. Verify Exchange Online configuration
4. Enable debug logging in `appsettings.json`
