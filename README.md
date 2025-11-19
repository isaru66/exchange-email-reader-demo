# Exchange Email Reader - Multi-Language Implementation

This repository provides implementations for reading Exchange emails using two different approaches: **IMAP** and **Microsoft Graph API**. Each approach is implemented in both **.NET** and **Java**.

## 📁 Project Structure

```
.
├── dotnet/
│   ├── imap/              # .NET IMAP implementation
│   └── msgraph/           # .NET Microsoft Graph implementation
└── java/
    ├── imap/              # Java IMAP implementation
    └── msgraph/           # Java Microsoft Graph implementation
```

## 🚀 Quick Start

Each implementation folder contains its own documentation:

### .NET Implementations
- **IMAP**: [`dotnet/imap/`](dotnet/imap/)
- **Microsoft Graph**: [`dotnet/msgraph/`](dotnet/msgraph/)

### Java Implementations
- **IMAP**: [`java/imap/`](java/imap/) - See [QUICKSTART.md](java/imap/QUICKSTART.md) and [README.md](java/imap/README.md)
- **Microsoft Graph**: [`java/msgraph/`](java/msgraph/) - See [QUICKSTART.md](java/msgraph/QUICKSTART.md) and [README.md](java/msgraph/README.md)

## 🔧 Configuration

### .NET Projects
Each .NET project uses `appsettings.json` for configuration:
- Copy `appsettings.template.json` to `appsettings.json`
- Update with your Exchange server or Azure AD credentials

### Java Projects
Each Java project uses environment variables:
- Copy `.env.example` to `.env`
- Update with your configuration
- Run `set-env.ps1` (Windows PowerShell) to load environment variables

## 📋 Implementation Approaches

### IMAP Approach
- Direct connection to Exchange Server via IMAP protocol
- Requires Exchange server IMAP access enabled
- Works with both Exchange Server and Exchange Online

### Microsoft Graph Approach
- Uses Microsoft Graph API for email access
- Requires Azure AD app registration
- OAuth 2.0 authentication
- Recommended for Microsoft 365/Exchange Online

## 🛠️ Prerequisites

### For .NET Implementations
- .NET SDK (version specified in each project)
- Visual Studio Code or Visual Studio (recommended)

### For Java Implementations
- Java Development Kit (JDK)
- Maven
- IDE (IntelliJ IDEA, Eclipse, or VS Code with Java extensions)

## 📚 Documentation

Each implementation contains:
- `plan.md` - Implementation planning and design decisions
- `IMPLEMENTATION_SUMMARY.md` (Java) - Technical implementation details
- `QUICKSTART.md` (Java) - Quick setup and running guide
- `README.md` (Java) - Detailed project documentation

## 🔒 Security Notes

- **Never commit** `.env`, `appsettings.json`, or any files containing credentials
- All sensitive configuration files are included in `.gitignore`
- Use environment variables or secure configuration management in production

## 🤝 Contributing

When adding new implementations or modifying existing ones:
1. Follow the existing project structure
2. Update relevant documentation files
3. Ensure `.gitignore` excludes sensitive files
4. Test thoroughly before committing