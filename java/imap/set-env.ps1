# Set Environment Variables for IMAP OAuth2 Demo
# Run this script before executing the application

# IMPORTANT: Replace the placeholder values with your actual credentials

# # Azure AD Configuration
# $env:AZURE_CLIENT_ID="" #nodejs-nodemailer-demo
# $env:AZURE_TENANT_ID=""
# $env:AZURE_CLIENT_SECRET=""

# # Target Mailbox
# $env:TARGET_MAILBOX="test@test.com"

Get-Content .env | foreach {
  $name, $value = $_.split('=')
  if ([string]::IsNullOrWhiteSpace($name) -or $name.Contains('#')) {
    # skip empty or comment line in ENV file
    return
  }
  Set-Content env:\$name $value
}


Write-Host "Environment variables set successfully!" -ForegroundColor Green
Write-Host ""
Write-Host "Current values:" -ForegroundColor Cyan
Write-Host "  AZURE_CLIENT_ID: $env:AZURE_CLIENT_ID"
Write-Host "  AZURE_TENANT_ID: $env:AZURE_TENANT_ID"
Write-Host "  AZURE_CLIENT_SECRET: ********"
Write-Host "  TARGET_MAILBOX: $env:TARGET_MAILBOX"
Write-Host ""
Write-Host "You can now run the application:" -ForegroundColor Yellow
Write-Host "  mvn clean compile exec:java `"-Dexec.mainClass=`com.example.imap.Main`""
