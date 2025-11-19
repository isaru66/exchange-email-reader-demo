# Microsoft Graph Email Access Demo

This project demonstrates how to access Microsoft Exchange/Outlook emails using the Microsoft Graph API with service principal (client credentials) authentication. It implements **Phase 1-3** from the implementation plan.

## Features Implemented

### Phase 1: Authentication Setup
- ✅ Azure AD configuration management
- ✅ Service principal authentication using Client Credentials Flow
- ✅ Secure credential handling via environment variables

### Phase 2: Microsoft Graph Client Setup
- ✅ Graph Service Client initialization
- ✅ Singleton client provider pattern
- ✅ Mail service wrapper for common operations

### Phase 3: Email Reading Implementation
- ✅ List messages from inbox and other folders
- ✅ Pagination support for large mailboxes
- ✅ Filter messages by:
  - Sender email address
  - Date range
  - Read/unread status
- ✅ Full-text search across messages
- ✅ Get detailed message information
- ✅ List and download attachments

## Prerequisites

### 1. Azure AD App Registration
You need to create an Azure AD application with service principal authentication:

1. Go to [Azure Portal](https://portal.azure.com) → Azure Active Directory → App registrations
2. Click "New registration"
3. Enter a name (e.g., "Graph Email Reader")
4. Click "Register"
5. Note the **Application (client) ID** and **Directory (tenant) ID**
6. Go to "Certificates & secrets" → "New client secret"
7. Create a secret and **save the value immediately** (it won't be shown again)

### 2. Configure API Permissions
1. Go to "API permissions" in your app registration
2. Click "Add a permission" → "Microsoft Graph" → "Application permissions"
3. Add these permissions (choose based on your needs):
   - `Mail.ReadBasic.All` - Read basic properties of all mailboxes (recommended minimum)
   - `Mail.Read` - Read all mail in all mailboxes (if you need full message content)
   - `Mail.ReadWrite` - Read and write mail in all mailboxes (if you need to modify messages)
4. Click "Grant admin consent" (required for application permissions)

### 3. Java Development Kit
- Java 11 or later
- Maven 3.6 or later

## Installation

1. Clone the repository:
```powershell
cd java/msgraph
```

2. Install dependencies:
```powershell
mvn clean install
```

## Configuration

1. Edit `set-env.ps1` and replace the placeholder values:
```powershell
$env:AZURE_CLIENT_ID = "your-client-id-here"
$env:AZURE_TENANT_ID = "your-tenant-id-here"
$env:AZURE_CLIENT_SECRET = "your-client-secret-here"
$env:GRAPH_USER_EMAIL = "user@yourdomain.com"
```

2. Run the configuration script:
```powershell
.\set-env.ps1
```

## Usage

### Build the Project
```powershell
mvn clean package
```

### Run the Demo Application
```powershell
# Using environment variable for user email
mvn exec:java -Dexec.mainClass="com.example.graph.Main"

# Or pass user email as argument
mvn exec:java -Dexec.mainClass="com.example.graph.Main" -Dexec.args="user@yourdomain.com"
```

### Run with Standalone JAR
```powershell
java -jar target/msgraph-email-demo-1.0-SNAPSHOT.jar user@yourdomain.com
```

## Code Examples

### Initialize Graph Client
```java
// Configuration from environment variables
GraphConfig config = new GraphConfig();

// Initialize client provider
GraphClientProvider clientProvider = GraphClientProvider.getInstance(config);

// Create service instances
GraphMailService mailService = new GraphMailService(clientProvider);
MessageReader messageReader = new MessageReader(clientProvider);
AttachmentHandler attachmentHandler = new AttachmentHandler(clientProvider);
```

### List Inbox Messages
```java
String userEmail = "user@yourdomain.com";
List<Message> messages = mailService.listInboxMessages(userEmail, 25);

for (Message message : messages) {
    System.out.println("Subject: " + message.getSubject());
    System.out.println("From: " + message.getFrom().getEmailAddress().getAddress());
    System.out.println("Received: " + message.getReceivedDateTime());
}
```

### Filter Unread Messages
```java
List<Message> unreadMessages = messageReader.filterByReadStatus(userEmail, false, 10);
```

### Search Messages
```java
List<Message> results = messageReader.searchMessages(userEmail, "meeting", 20);
```

### Filter by Sender
```java
List<Message> fromBoss = messageReader.filterBySender(userEmail, "boss@company.com", 10);
```

### Filter by Date Range
```java
OffsetDateTime startDate = OffsetDateTime.now().minusDays(7);
OffsetDateTime endDate = OffsetDateTime.now();
List<Message> recentMessages = messageReader.filterByDateRange(userEmail, startDate, endDate, 50);
```

### Download Attachments
```java
// List attachments
List<Attachment> attachments = attachmentHandler.listAttachments(userEmail, messageId);

// Download all attachments
List<File> files = attachmentHandler.downloadAllAttachments(userEmail, messageId, "./downloads");

// Download specific attachment
File file = attachmentHandler.downloadAttachment(userEmail, messageId, attachmentId, "./downloads");
```

## Project Structure

```
src/main/java/com/example/graph/
├── Main.java                          # Demo application entry point
├── config/
│   └── GraphConfig.java              # Azure AD configuration
├── auth/
│   ├── GraphAuthProvider.java        # Authentication provider
│   └── GraphClientProvider.java      # Graph client singleton
└── mail/
    ├── GraphMailService.java         # Basic mail operations
    ├── MessageReader.java            # Advanced reading with filters
    └── AttachmentHandler.java        # Attachment management
```

## Security Best Practices

1. **Never commit credentials** - Use environment variables or Azure Key Vault
2. **Use least privilege** - Only request permissions you need
3. **Rotate secrets regularly** - Change client secrets periodically
4. **Restrict mailbox access** - Use application access policies to limit which mailboxes can be accessed
5. **Monitor usage** - Enable logging and auditing in Azure AD
6. **Use managed identities** - When running on Azure, use managed identities instead of client secrets

## Troubleshooting

### Authentication Errors
- Verify client ID, tenant ID, and client secret are correct
- Ensure admin consent has been granted for application permissions
- Check that the client secret hasn't expired

### Permission Errors
- Verify application permissions are configured (not delegated permissions)
- Ensure admin consent has been granted
- Wait a few minutes after granting permissions for changes to propagate

### User Not Found Errors
- Verify the user email address is correct
- Ensure the user exists in the Azure AD tenant
- Check that you're using the user's User Principal Name (UPN)

### Throttling (429 Errors)
- Implement exponential backoff retry logic
- Reduce the number of concurrent requests
- Use batch requests where possible

## Dependencies

- **Microsoft Graph SDK**: 6.15.0
- **Azure Identity**: 1.13.2
- **SLF4J**: 2.0.9

## Next Steps (Not Implemented Yet)

The following phases from the plan are not yet implemented:

- **Phase 4**: Sending emails
- **Phase 5**: Advanced error handling and retry logic
- **Phase 6**: Comprehensive testing

## References

- [Microsoft Graph Java SDK Documentation](https://learn.microsoft.com/en-us/graph/sdks/sdks-overview)
- [Microsoft Graph API Reference](https://learn.microsoft.com/en-us/graph/api/overview)
- [Azure Identity Library](https://learn.microsoft.com/en-us/java/api/overview/azure/identity-readme)
- [Application Permissions](https://learn.microsoft.com/en-us/graph/permissions-reference)

## License

This is a demonstration project for educational purposes.
