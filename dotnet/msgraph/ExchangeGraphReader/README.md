# Exchange Online Reader - Microsoft Graph API

A .NET 9 console application that reads emails from Exchange Online mailboxes using Microsoft Graph API with service principal (client credentials) authentication.

## Features

- 🔐 **Service Principal Authentication** - Uses Azure AD client credentials flow
- 📧 **Email Reading** - Read emails from any folder in Exchange Online
- 🔍 **Search & Filter** - Search messages with OData queries
- 📎 **Attachment Support** - View and retrieve message attachments
- 📊 **Pagination** - Handle large mailboxes efficiently
- 📁 **Folder Management** - List and navigate mail folders
- 🎯 **Flexible Filtering** - Filter by read/unread status, date, and more

## Prerequisites

### Azure AD Setup

1. **Azure AD Application Registration**
   - Go to [Azure Portal](https://portal.azure.com) → Azure Active Directory → App Registrations
   - Click "New registration"
   - Enter a name (e.g., "Exchange Graph Reader")
   - Select "Accounts in this organizational directory only"
   - Click "Register"
   - Note the **Application (client) ID** and **Directory (tenant) ID**

2. **Create Client Secret**
   - In your app registration, go to "Certificates & secrets"
   - Click "New client secret"
   - Enter a description and select expiration period
   - Click "Add"
   - **Copy the secret value immediately** (you won't be able to see it again)

3. **Configure API Permissions**
   - In your app registration, go to "API permissions"
   - Click "Add a permission"
   - Select "Microsoft Graph"
   - Select "Application permissions"
   - Add the following permissions:
     - `Mail.Read` (to read emails)
     - Optionally: `Mail.ReadWrite` (if you need to modify emails)
     - Optionally: `User.Read.All` (if you need user information)
   - Click "Grant admin consent for [Your Tenant]"

4. **Configure Mailbox Access (Optional but Recommended)**
   
   By default, the application can access ALL mailboxes in your tenant. To restrict access to specific mailboxes:

   ```powershell
   # Install Exchange Online PowerShell module if not already installed
   Install-Module -Name ExchangeOnlineManagement
   
   # Connect to Exchange Online
   Connect-ExchangeOnline -UserPrincipalName admin@yourdomain.com
   
   # Create a mail-enabled security group with the mailboxes you want to allow access to
   # (Do this in Azure AD portal or using Azure AD PowerShell)
   
   # Create an application access policy
   New-ApplicationAccessPolicy `
       -AppId "<YOUR_CLIENT_ID>" `
       -PolicyScopeGroupId "<SECURITY_GROUP_EMAIL>" `
       -AccessRight RestrictAccess `
       -Description "Restrict Graph API access to specific mailboxes"
   
   # Test the policy
   Test-ApplicationAccessPolicy -Identity "user@yourdomain.com" -AppId "<YOUR_CLIENT_ID>"
   ```

### Development Environment

- [.NET 9 SDK](https://dotnet.microsoft.com/download/dotnet/9.0)
- Visual Studio 2022, VS Code, or any text editor
- PowerShell (for environment setup)

## Installation

1. **Clone or download the repository**

2. **Navigate to the project directory**
   ```powershell
   cd dotnet/msgraph/ExchangeGraphReader
   ```

3. **Restore NuGet packages**
   ```powershell
   dotnet restore
   ```

4. **Configure the application**

   Choose one of the following methods:

   **Option A: Using appsettings.json**
   
   Edit `appsettings.json` and fill in your values:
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

   **Option B: Using Environment Variables**
   
   Copy and edit the environment setup script:
   ```powershell
   Copy-Item set-env.template.ps1 set-env.ps1
   # Edit set-env.ps1 with your values
   .\set-env.ps1
   ```

## Usage

### Run the Application

```powershell
dotnet run
```

### Interactive Menu

The application provides an interactive menu with the following options:

1. **List all mail folders** - Shows all available folders in the mailbox
2. **Read messages from Inbox** - Displays recent messages from Inbox
3. **Read unread messages only** - Filters and shows only unread emails
4. **Read messages from specific folder** - Access emails from any folder
5. **Search messages** - Search using OData queries
6. **View message details** - Display full message with body content
7. **Get all messages with pagination** - Retrieve large numbers of messages
0. **Exit** - Close the application

### Example Workflows

**Reading Inbox Messages:**
```
Select option: 2
Enter number of messages to retrieve: 10
[Shows list of 10 most recent emails]
View details? Enter message number: 1
[Shows full email details]
Show attachments? y
[Shows attachment information]
```

**Searching for Emails:**
```
Select option: 5
Enter search query: "subject:invoice"
[Shows all messages with "invoice" in the subject]
```

**Reading from Specific Folder:**
```
Select option: 4
Enter folder name: Sent Items
[Shows messages from Sent Items folder]
```

## Configuration Options

### Azure AD Configuration

| Setting | Description | Required |
|---------|-------------|----------|
| `TenantId` | Your Azure AD tenant ID | Yes |
| `ClientId` | Application (client) ID from app registration | Yes |
| `ClientSecret` | Client secret value | Yes |
| `Scopes` | OAuth2 scopes (use `["https://graph.microsoft.com/.default"]`) | Yes |

### Graph API Configuration

| Setting | Description | Default |
|---------|-------------|---------|
| `MailboxEmail` | Email address of the mailbox to access | Required |
| `MaxResults` | Maximum number of messages to retrieve per request | 50 |

## Search Query Examples

Microsoft Graph supports powerful OData search queries:

- `"subject:report"` - Search in subject field
- `"from:john@example.com"` - Search by sender
- `"hasAttachments:true"` - Messages with attachments
- `"received>=2024-01-01"` - Messages received after a date
- `"importance:high"` - High importance messages

## Troubleshooting

### Common Issues

**Error: AADSTS700016 (Application not found)**
- Verify your Client ID and Tenant ID are correct
- Ensure the application exists in your Azure AD tenant

**Error: Unauthorized (401)**
- Check that admin consent was granted for API permissions
- Verify your client secret is correct and not expired

**Error: Forbidden (403)**
- Ensure the application has `Mail.Read` permission granted
- Check if Application Access Policy is blocking access
- Verify the mailbox email address is correct

**Error: ErrorMailboxNotFound**
- The mailbox email address doesn't exist or is incorrect
- Ensure you're using the primary SMTP address

**Error: Throttling (429)**
- The application is making too many requests
- The SDK automatically handles retries with exponential backoff
- Consider adding delays between operations

### Enable Debug Logging

Edit `appsettings.json` to enable detailed logging:

```json
{
  "Logging": {
    "LogLevel": {
      "Default": "Debug",
      "Microsoft": "Information",
      "System": "Information"
    }
  }
}
```

## Security Best Practices

1. **Never commit secrets to source control**
   - Add `appsettings.json` and `set-env.ps1` to `.gitignore`
   - Use Azure Key Vault for production deployments

2. **Use least privilege permissions**
   - Only grant `Mail.Read` if you don't need to modify emails
   - Use Application Access Policy to restrict mailbox access

3. **Rotate secrets regularly**
   - Set expiration dates on client secrets
   - Update secrets before they expire

4. **Monitor application usage**
   - Review Azure AD sign-in logs
   - Monitor Graph API usage in Azure portal

5. **Consider using Managed Identities**
   - For Azure-hosted applications, use managed identities instead of client secrets

## Architecture

```
ExchangeGraphReader/
├── Config/
│   ├── AzureAdConfig.cs      # Azure AD configuration
│   └── GraphConfig.cs         # Graph API configuration
├── Auth/
│   ├── GraphTokenProvider.cs # OAuth2 token acquisition
│   └── GraphClientFactory.cs # Graph client creation
├── Mail/
│   ├── GraphMailReader.cs    # Email reading operations
│   └── MessageProcessor.cs   # Message display and formatting
└── Program.cs                # Main application and DI setup
```

## API Reference

### GraphMailReader Methods

- `GetMailFoldersAsync()` - Retrieve all mail folders
- `GetInboxMessagesAsync(maxResults, unreadOnly)` - Get messages from Inbox
- `GetMessagesAsync(folderName, maxResults, unreadOnly)` - Get messages from specific folder
- `GetAllMessagesAsync(folderName, maxPages)` - Get all messages with pagination
- `GetMessageDetailsAsync(messageId)` - Get full message details
- `SearchMessagesAsync(searchQuery)` - Search messages
- `GetAttachmentsAsync(messageId)` - Get message attachments
- `MarkAsReadAsync(messageId)` - Mark message as read

## Resources

- [Microsoft Graph Mail API Documentation](https://learn.microsoft.com/graph/api/resources/mail-api-overview)
- [Microsoft Graph SDK for .NET](https://learn.microsoft.com/graph/sdks/sdks-overview)
- [Azure Identity Library](https://learn.microsoft.com/dotnet/api/overview/azure/identity-readme)
- [Application Permissions](https://learn.microsoft.com/graph/auth-v2-service)
- [OData Query Parameters](https://learn.microsoft.com/graph/query-parameters)

## License

This project is provided as-is for educational and demonstration purposes.
