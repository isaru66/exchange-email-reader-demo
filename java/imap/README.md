# JavaMail IMAP with OAuth2 Authentication

A Java application demonstrating how to access Microsoft Exchange/Outlook mailboxes using the IMAP protocol with OAuth2 authentication via Azure AD Client Credentials flow.

## Overview

This project implements secure mailbox access using:
- **JavaMail API** (Jakarta Mail) for IMAP protocol
- **MSAL4J** (Microsoft Authentication Library) for OAuth2 token acquisition
- **Azure AD Client Credentials flow** for application-level authentication

## Prerequisites

### 1. Azure AD App Registration

You need to register an application in Azure AD and configure it:

1. Go to [Azure Portal](https://portal.azure.com) → Azure Active Directory → App registrations
2. Create a new application registration
3. Note the following values:
   - **Application (client) ID**
   - **Directory (tenant) ID**
4. Create a **client secret**:
   - Go to Certificates & secrets → New client secret
   - Copy the secret value (it won't be shown again)
5. Configure API permissions:
   - Go to API permissions → Add a permission
   - Select **Office 365 Exchange Online**
   - Choose **Application permissions**
   - Add `IMAP.AccessAsApp` permission
   - **Grant admin consent** for the permission

### 2. Grant Mailbox Access

The Azure AD application must be granted access to specific mailboxes using Exchange Online PowerShell:

```powershell
# Connect to Exchange Online
Connect-ExchangeOnline

# Grant mailbox access to the service principal
Add-MailboxPermission -Identity "user@domain.com" -User <ClientId> -AccessRights FullAccess

# Verify the permission
Get-MailboxPermission -Identity "user@domain.com" | Where-Object {$_.User -like "*<ClientId>*"}
```

Replace `<ClientId>` with your Azure AD application's client ID and `user@domain.com` with the target mailbox.

### 3. Enable IMAP for the Mailbox

Ensure IMAP is enabled for the target mailbox:

```powershell
# Check IMAP status
Get-CASMailbox -Identity "user@domain.com" | Select-Object ImapEnabled

# Enable IMAP if disabled
Set-CASMailbox -Identity "user@domain.com" -ImapEnabled $true
```

## Setup

### 1. Environment Variables

Create a `.env` file or set the following environment variables:

```bash
# Azure AD Configuration
AZURE_CLIENT_ID=your-client-id-here
AZURE_TENANT_ID=your-tenant-id-here
AZURE_CLIENT_SECRET=your-client-secret-here

# Target Mailbox
TARGET_MAILBOX=user@domain.com
```

**Important:** Never commit credentials to source control. The `.gitignore` file is configured to exclude `.env` files.

### 2. Build the Project

```bash
# Using Maven
mvn clean install
```

## Running the Application

### Using Maven

```bash
mvn clean compile exec:java -Dexec.mainClass="com.example.imap.Main"
```

### Using Java

```bash
# Compile
mvn clean package

# Run
java -jar target/imap-oauth2-demo-1.0.0-SNAPSHOT.jar
```

## Project Structure

```
src/main/java/com/example/imap/
├── Main.java                          # Main application entry point
├── config/
│   └── AzureAdConfig.java            # Azure AD configuration management
├── auth/
│   ├── OAuth2TokenProvider.java      # OAuth2 token acquisition and caching
│   └── OAuth2Authenticator.java      # JavaMail authenticator for OAuth2
└── mail/
    ├── ImapMailReader.java           # IMAP connection and session management
    ├── MailboxManager.java           # Folder operations and message retrieval
    └── MessageProcessor.java         # Email message processing and parsing
```

## Features

### Phase 1: OAuth2 Token Acquisition ✅
- Azure AD Client Credentials flow implementation
- Token caching with automatic expiration handling
- Token refresh mechanism

### Phase 2: JavaMail OAuth2 Integration ✅
- XOAUTH2 authentication mechanism
- Secure IMAP connection over SSL/TLS
- Session configuration and management

### Phase 3: Mailbox Reading Implementation ✅
- List all folders in the mailbox
- Open and navigate folders
- Retrieve messages with pagination
- Extract message details:
  - Subject, From, To, CC, BCC
  - Dates (sent, received)
  - Message body (text and HTML)
  - Attachment information
- Handle multipart MIME messages

## Usage Examples

### List All Folders

```java
MailboxManager mailboxManager = new MailboxManager(store);
List<String> folders = mailboxManager.listFolders();
folders.forEach(System.out::println);
```

### Read Latest Messages

```java
Folder inbox = mailboxManager.openInbox(true); // Read-only
Message[] messages = mailboxManager.getLatestMessages(inbox, 10);

MessageProcessor processor = new MessageProcessor();
for (Message message : messages) {
    MessageProcessor.EmailMessage email = processor.processMessage(message);
    processor.printMessage(email);
}

mailboxManager.closeFolder(inbox, false);
```

### Get Folder Information

```java
String info = mailboxManager.getFolderInfo("INBOX");
System.out.println(info);
```

## Troubleshooting

### Authentication Failures

**Problem:** Unable to authenticate with OAuth2

**Solutions:**
- Verify `IMAP.AccessAsApp` permission is granted with admin consent
- Ensure the client secret is correct and not expired
- Check tenant ID and client ID are correct
- Verify the service principal has mailbox access (use Exchange PowerShell)

### Connection Timeouts

**Problem:** Connection to IMAP server times out

**Solutions:**
- Check network connectivity to `outlook.office365.com`
- Verify firewall allows outbound connections on port 993
- Ensure IMAP is enabled for the mailbox
- Try increasing timeout values in `ImapMailReader.java`

### XOAUTH2 Not Supported

**Problem:** Server doesn't support XOAUTH2 mechanism

**Solutions:**
- Ensure using latest version of Jakarta Mail and Angus Mail
- Verify IMAP is enabled at the organizational level
- Check OAuth2 is enabled for IMAP protocol in Exchange Online

### Token Expiration

**Problem:** Token expires during long-running operations

**Solution:** The application automatically handles token refresh. If issues persist:
- Check token caching logic in `OAuth2TokenProvider`
- Verify token expiration buffer is sufficient (currently 5 minutes)

## Security Best Practices

1. **Never hardcode credentials** - Use environment variables or secure configuration
2. **Rotate client secrets regularly** - Set expiration dates for secrets
3. **Use read-only mode** when possible - Prevents accidental modifications
4. **Enable audit logging** - Monitor mailbox access in Exchange Online
5. **Limit permissions** - Grant only necessary folder access via Exchange PowerShell
6. **Secure token storage** - Tokens in memory only, not persisted to disk

## Dependencies

- **Jakarta Mail API** 2.1.2 - JavaMail API specification
- **Angus Mail** 2.0.2 - Jakarta Mail implementation
- **MSAL4J** 1.14.0 - Microsoft Authentication Library for Java
- **SLF4J** 2.0.9 - Logging framework

## References

- [JavaMail API Documentation](https://eclipse-ee4j.github.io/mail/)
- [MSAL4J Documentation](https://learn.microsoft.com/azure/active-directory/develop/msal-overview)
- [Microsoft OAuth2 for IMAP](https://learn.microsoft.com/exchange/client-developer/legacy-protocols/how-to-authenticate-an-imap-pop-smtp-application-by-using-oauth)
- [Azure AD App Registration](https://learn.microsoft.com/azure/active-directory/develop/quickstart-register-app)

## License

This is a demonstration project for educational purposes.

## Support

For issues related to:
- **Azure AD:** Check Azure AD documentation and support
- **Exchange Online:** Check Microsoft 365 admin center
- **JavaMail:** Check Jakarta Mail project documentation
