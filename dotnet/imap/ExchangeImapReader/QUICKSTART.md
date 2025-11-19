# Exchange Online IMAP Reader - Quick Start Guide

## Quick Setup Steps

### 1. Azure AD Configuration

1. **Create App Registration**
   ```
   Portal: https://portal.azure.com
   Path: Azure Active Directory → App Registrations → New registration
   ```

2. **Copy Credentials**
   - Application (client) ID
   - Directory (tenant) ID
   - Create and copy Client Secret

3. **Add API Permission**
   ```
   API: Office 365 Exchange Online
   Permission Type: Application permissions
   Permission: Exchange.ManageAsApp
   Action: Grant admin consent
   ```

### 2. Exchange Online Setup

Run these PowerShell commands:

```powershell
# Install module
Install-Module -Name ExchangeOnlineManagement -Force

# Connect
Connect-ExchangeOnline -UserPrincipalName admin@yourdomain.com

# Enable IMAP
Set-CASMailbox -Identity "mailbox@yourdomain.com" -ImapEnabled $true

# Grant access (use Object ID from Enterprise Applications in Azure AD)
Add-MailboxPermission -Identity "mailbox@yourdomain.com" -User <OBJECT-ID> -AccessRights FullAccess
```

### 3. Configure Application

1. Copy template file:
   ```powershell
   Copy-Item appsettings.template.json appsettings.json
   ```

2. Edit `appsettings.json` with your values:
   - TenantId
   - ClientId
   - ClientSecret
   - MailboxEmail

### 4. Build and Run

```powershell
dotnet restore
dotnet build
dotnet run
```

## Expected Output

```
Exchange Online IMAP Reader with OAuth2
================================================================================

Connecting to Exchange Online IMAP server...
✓ Connected successfully

Authenticating with OAuth2 (Service Principal)...
✓ Authenticated successfully

Retrieving mailbox folders...
✓ Found X folders:
  - INBOX
  - Sent Items
  - Drafts
  ...

Reading messages from Inbox...
✓ Retrieved X messages

[Message Summary Table]
```

## Common Issues

### Issue: Authentication failed
**Solution:** Verify service principal has Exchange.ManageAsApp permission and mailbox access

### Issue: IMAP not enabled
**Solution:** Run `Set-CASMailbox -Identity "mailbox@yourdomain.com" -ImapEnabled $true`

### Issue: Cannot find Object ID
**Solution:** Go to Azure Portal → Enterprise Applications → Search for your app → Copy Object ID

## Next Steps

- Review README.md for detailed documentation
- Configure logging levels in appsettings.json
- Implement custom message filtering
- Add error handling for production use
