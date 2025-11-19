# Exchange Online IMAP Reader - Environment Setup

# Azure AD Configuration
$env:AzureAd__TenantId = "your-tenant-id-here"
$env:AzureAd__ClientId = "your-client-id-here"
$env:AzureAd__ClientSecret = "your-client-secret-here"

# IMAP Configuration
$env:Imap__MailboxEmail = "mailbox@yourdomain.com"

Write-Host "✓ Environment variables set successfully!" -ForegroundColor Green
Write-Host ""
Write-Host "You can now run the application with: dotnet run" -ForegroundColor Cyan
Write-Host ""
Write-Host "Note: These environment variables are only set for this PowerShell session." -ForegroundColor Yellow
