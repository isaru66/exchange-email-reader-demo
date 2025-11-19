# Quick Start Guide

This guide will help you get the IMAP OAuth2 demo running quickly.

## Step 1: Azure AD Setup (5-10 minutes)

### 1.1 Register Application
1. Go to [Azure Portal](https://portal.azure.com)
2. Navigate to: **Azure Active Directory** → **App registrations** → **New registration**
3. Enter a name (e.g., "IMAP OAuth2 Demo")
4. Click **Register**

### 1.2 Note the IDs
After registration, copy these values from the **Overview** page:
- **Application (client) ID**
- **Directory (tenant) ID**

### 1.3 Create Client Secret
1. Go to **Certificates & secrets** → **New client secret**
2. Add a description (e.g., "Demo Secret")
3. Select expiration (e.g., 6 months)
4. Click **Add**
5. **IMPORTANT:** Copy the secret **Value** immediately (you can't retrieve it later)

### 1.4 Add API Permission
1. Go to **API permissions** → **Add a permission**
2. Select **APIs my organization uses**
3. Search for and select **Office 365 Exchange Online**
4. Select **Application permissions**
5. Check **IMAP.AccessAsApp**
6. Click **Add permissions**
7. Click **Grant admin consent for [Your Organization]** ✓

## Step 2: Exchange Online Setup (2-3 minutes)

### 2.1 Connect to Exchange Online PowerShell

```powershell
# Install module if not already installed
Install-Module -Name ExchangeOnlineManagement

# Connect
Connect-ExchangeOnline
```

### 2.2 Grant Mailbox Access

Replace the values with your actual client ID and target mailbox:

```powershell
# Grant full access
Add-MailboxPermission -Identity "user@domain.com" -User "your-client-id-here" -AccessRights FullAccess

# Verify the permission was added
Get-MailboxPermission -Identity "user@domain.com" | Where-Object {$_.User -like "*your-client-id*"}
```

### 2.3 Enable IMAP (if needed)

```powershell
# Check if IMAP is enabled
Get-CASMailbox -Identity "user@domain.com" | Select-Object ImapEnabled

# Enable IMAP if it shows False
Set-CASMailbox -Identity "user@domain.com" -ImapEnabled $true
```

## Step 3: Configure Application (1 minute)

### Option A: Using PowerShell Script (Recommended)

1. Edit `set-env.ps1` and replace the placeholder values:
```powershell
$env:AZURE_CLIENT_ID="paste-your-client-id-here"
$env:AZURE_TENANT_ID="paste-your-tenant-id-here"
$env:AZURE_CLIENT_SECRET="paste-your-client-secret-here"
$env:TARGET_MAILBOX="user@yourdomain.com"
```

2. Run the script:
```powershell
.\set-env.ps1
```

### Option B: Manual Environment Variables

Set environment variables in your PowerShell session:
```powershell
$env:AZURE_CLIENT_ID="your-client-id"
$env:AZURE_TENANT_ID="your-tenant-id"
$env:AZURE_CLIENT_SECRET="your-client-secret"
$env:TARGET_MAILBOX="user@domain.com"
```

### Option C: Create .env File

1. Copy `.env.example` to `.env`:
```powershell
Copy-Item .env.example .env
```

2. Edit `.env` with your values (Note: You'll need to manually load these in your shell)

## Step 4: Build and Run (1 minute)

### Build the Project
```bash
mvn clean install
```

### Run the Application
```bash
mvn exec:java -Dexec.mainClass="com.example.imap.Main"
```

## Expected Output

If successful, you should see:

```
================================================================================
Available Folders:
================================================================================
  - INBOX
  - Drafts
  - Sent Items
  - Deleted Items
  ...

================================================================================
INBOX Information:
================================================================================
Total Messages: 42
New Messages: 5
Unread Messages: 10

================================================================================
Latest 5 Messages:
================================================================================

================================================================================
Subject: Test Email
From: sender@domain.com
To: user@domain.com
Received: Wed Nov 19 10:30:00 PST 2025
Sent: Wed Nov 19 10:29:45 PST 2025

Body (Text):
This is a test email message...
================================================================================
...
```

## Troubleshooting

### Error: "Required environment variable not set"
**Solution:** Ensure all four environment variables are set correctly. Run `set-env.ps1` or set them manually.

### Error: "OAuth2 token acquisition failed"
**Possible causes:**
- Incorrect client ID, tenant ID, or client secret
- Client secret expired
- Admin consent not granted

**Solution:** Verify your Azure AD configuration and ensure admin consent is granted.

### Error: "Authentication failed"
**Possible causes:**
- Service principal doesn't have mailbox access
- IMAP not enabled for the mailbox
- Wrong target mailbox email

**Solution:** 
1. Run the Exchange PowerShell commands again to grant access
2. Verify IMAP is enabled: `Get-CASMailbox -Identity "user@domain.com"`

### Error: "Connection timeout"
**Possible causes:**
- Network firewall blocking port 993
- IMAP disabled at organization level

**Solution:**
1. Check firewall allows outbound HTTPS on port 993
2. Contact your Exchange administrator to verify IMAP is enabled

## Next Steps

Once the application runs successfully:

1. **Explore the code** - Review the implementation in `src/main/java/com/example/imap/`
2. **Customize message processing** - Modify `MessageProcessor.java` to extract additional data
3. **Add filtering** - Use `SearchTerm` in `MailboxManager.searchMessages()` to filter messages
4. **Implement Phase 4** - Add error handling and retry logic as per the plan
5. **Create tests** - Implement Phase 5 unit and integration tests

## Support Resources

- **Azure AD Issues:** [Azure AD Documentation](https://learn.microsoft.com/azure/active-directory/)
- **Exchange Online:** [Exchange Online Documentation](https://learn.microsoft.com/exchange/exchange-online)
- **JavaMail API:** [Jakarta Mail Documentation](https://eclipse-ee4j.github.io/mail/)
- **MSAL4J:** [MSAL4J Documentation](https://learn.microsoft.com/azure/active-directory/develop/msal-overview)

## Security Reminders

⚠️ **Never commit credentials to source control**
- The `.gitignore` excludes `.env` files
- Keep `set-env.ps1` out of version control after adding real values
- Rotate client secrets regularly
- Use Azure Key Vault for production deployments
