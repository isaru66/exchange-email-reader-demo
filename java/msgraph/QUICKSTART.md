# Microsoft Graph Email Access - Quick Start Guide

## 1. Azure AD Setup (One-Time)

### Create Azure AD Application
1. Go to [Azure Portal](https://portal.azure.com)
2. Navigate to: **Azure Active Directory** → **App registrations** → **New registration**
3. Name: `Graph Email Reader` (or your preferred name)
4. Click **Register**
5. **Save these values:**
   - Application (client) ID: `________________________________________`
   - Directory (tenant) ID: `________________________________________`

### Create Client Secret
1. In your app registration, go to **Certificates & secrets**
2. Click **New client secret**
3. Description: `Demo Secret`
4. Expires: Choose appropriate duration (recommended: 6 months to 1 year)
5. Click **Add**
6. **⚠️ IMMEDIATELY COPY THE SECRET VALUE** (shown only once)
   - Client Secret Value: `________________________________________`

### Configure API Permissions
1. Go to **API permissions** → **Add a permission**
2. Select **Microsoft Graph** → **Application permissions**
3. Add these permissions:
   - ☑️ `Mail.ReadBasic.All` (minimum - basic email reading)
   - ☑️ `Mail.Read` (optional - full message content)
4. Click **Add permissions**
5. Click **Grant admin consent for [Your Org]** ⚠️ **REQUIRED**
6. Wait for status to show green checkmarks

## 2. Configure the Application

Edit `set-env.ps1`:
```powershell
$env:AZURE_CLIENT_ID = "paste-your-client-id-here"
$env:AZURE_TENANT_ID = "paste-your-tenant-id-here"
$env:AZURE_CLIENT_SECRET = "paste-your-client-secret-here"
$env:GRAPH_USER_EMAIL = "user@yourdomain.com"  # Mailbox to access
```

Run the configuration:
```powershell
.\set-env.ps1
```

## 3. Build and Run

```powershell
# Build the project
mvn clean package

# Run the demo
mvn exec:java -Dexec.mainClass="com.example.graph.Main"
```

## 4. Expected Output

You should see:
```
=== Phase 1: Authentication Setup ===
Configuration loaded successfully
Client ID: a1b2****c3d4
Tenant ID: e5f6-...

=== Phase 2: Graph Client Initialization ===
Graph client initialized successfully

=== Phase 3: Email Reading Operations ===

--- Listing Inbox Messages ---
Found 10 messages in inbox:
  [1] Subject: Team Meeting Tomorrow
      From: colleague@company.com
      Received: 2025-11-19 14:30:00
      Read: false, Attachments: true

...
```

## Troubleshooting

### Error: "Environment variable AZURE_CLIENT_ID is not set"
- Run `.\set-env.ps1` first
- Verify values are not empty in the script

### Error: "Failed to create Azure credential"
- Check client ID, tenant ID, and client secret are correct
- Verify client secret hasn't expired

### Error: "Forbidden" or "Access Denied"
- Ensure you clicked "Grant admin consent" in Azure Portal
- Wait 5-10 minutes for permissions to propagate
- Verify you're using **Application** permissions, not Delegated

### Error: "User not found"
- Verify `GRAPH_USER_EMAIL` is a valid user in your tenant
- Use the user's User Principal Name (UPN), typically their email address

## What This Demo Does

1. ✅ Authenticates using service principal (client credentials flow)
2. ✅ Lists the 10 most recent inbox messages
3. ✅ Shows all mail folders and their counts
4. ✅ Filters unread messages
5. ✅ Searches for messages containing "meeting"
6. ✅ Gets detailed information about the first message
7. ✅ Lists attachments (if present)

## Next Steps

- Modify `Main.java` to customize the demo behavior
- Explore the `MessageReader` class for more filtering options
- Try downloading attachments with `AttachmentHandler`
- Implement your own email processing logic

## Security Reminder

🔒 **Never commit credentials to source control!**
- Add `set-env.ps1` to `.gitignore` if you're using Git
- Use Azure Key Vault for production environments
- Rotate client secrets regularly
