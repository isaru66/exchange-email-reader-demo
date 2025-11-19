# Quick Start Guide - Exchange Graph Reader

This guide will help you get the application running in under 10 minutes.

## Step 1: Azure AD Setup (5 minutes)

### 1.1 Create App Registration

1. Go to https://portal.azure.com
2. Navigate to **Azure Active Directory** → **App registrations** → **New registration**
3. Fill in:
   - **Name**: `Exchange Graph Reader`
   - **Supported account types**: `Accounts in this organizational directory only`
4. Click **Register**
5. **Copy and save**:
   - Application (client) ID
   - Directory (tenant) ID

### 1.2 Create Client Secret

1. In your app, go to **Certificates & secrets**
2. Click **New client secret**
3. Description: `Graph Reader Secret`
4. Expires: `6 months` (or your preference)
5. Click **Add**
6. **IMMEDIATELY COPY the secret value** (you won't see it again!)

### 1.3 Grant Permissions

1. Go to **API permissions**
2. Click **Add a permission** → **Microsoft Graph** → **Application permissions**
3. Search and add: `Mail.Read`
4. Click **Add permissions**
5. Click **Grant admin consent for [Your Tenant]**
6. Click **Yes** to confirm

## Step 2: Configure the Application (2 minutes)

### 2.1 Edit Configuration File

1. Navigate to the project folder:
   ```powershell
   cd dotnet/msgraph/ExchangeGraphReader
   ```

2. Open `appsettings.json` and update:
   ```json
   {
     "AzureAd": {
       "TenantId": "paste-your-tenant-id-here",
       "ClientId": "paste-your-client-id-here",
       "ClientSecret": "paste-your-client-secret-here",
       "Scopes": [ "https://graph.microsoft.com/.default" ]
     },
     "Graph": {
       "MailboxEmail": "user@yourdomain.com",
       "MaxResults": 50
     }
   }
   ```

3. Save the file

## Step 3: Run the Application (1 minute)

### 3.1 Build and Run

```powershell
# Restore dependencies
dotnet restore

# Build the project
dotnet build

# Run the application
dotnet run
```

### 3.2 Test It Out

When the menu appears, try:

```
Select an option: 2
[Read messages from Inbox]

Enter number of messages to retrieve: 5

[You should see your latest 5 emails!]
```

## Quick Test Checklist

✅ **App registration created** in Azure AD  
✅ **Client secret created** and saved  
✅ **Mail.Read permission** granted with admin consent  
✅ **appsettings.json** updated with your values  
✅ **Application runs** without errors  
✅ **Messages displayed** from your mailbox  

## Common First-Time Issues

### Issue: "Application not found" Error

**Solution**: Double-check your Tenant ID and Client ID in `appsettings.json`

### Issue: "Unauthorized" Error

**Solution**: 
- Verify you granted **admin consent** for the permissions
- Check that you copied the client secret correctly (no extra spaces)

### Issue: "Mailbox not found" Error

**Solution**: 
- Verify the email address in `MailboxEmail` is correct
- Ensure you're using the primary SMTP address (not an alias)

### Issue: "Forbidden" Error

**Solution**:
- The app needs `Mail.Read` **Application** permission (not Delegated)
- Admin consent must be granted
- If using Application Access Policy, verify the policy allows access

## Next Steps

Now that it's working, you can:

1. **Restrict Access** - Configure Application Access Policy (see README.md)
2. **Explore Features** - Try the search and filter options
3. **Customize** - Modify the code for your specific needs
4. **Secure Secrets** - Move secrets to Azure Key Vault for production

## Environment Variables Alternative

Instead of editing `appsettings.json`, you can use environment variables:

```powershell
# Copy the template
Copy-Item set-env.template.ps1 set-env.ps1

# Edit set-env.ps1 with your values

# Run it
.\set-env.ps1

# Run the app
dotnet run
```

## Getting Help

If you're stuck:

1. Check the full [README.md](README.md) for detailed troubleshooting
2. Review Azure AD sign-in logs in the Azure Portal
3. Enable debug logging in `appsettings.json`:
   ```json
   {
     "Logging": {
       "LogLevel": {
         "Default": "Debug"
       }
     }
   }
   ```

## Success! 🎉

You should now be reading emails from Exchange Online via Microsoft Graph API!

**Total Time**: ~8 minutes
