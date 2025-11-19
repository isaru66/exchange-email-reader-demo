# Template for setting environment variables for Exchange Graph Reader
# Copy this file to set-env.ps1 and fill in your actual values
# DO NOT commit set-env.ps1 to source control

# Azure AD Configuration
$env:AZURE_TENANT_ID = "your-tenant-id"
$env:AZURE_CLIENT_ID = "your-client-id"
$env:AZURE_CLIENT_SECRET = "your-client-secret"

# Graph Configuration
$env:GRAPH_MAILBOX_EMAIL = "mailbox@yourdomain.com"

Write-Host "Environment variables set successfully!" -ForegroundColor Green
Write-Host "AZURE_TENANT_ID: $env:AZURE_TENANT_ID"
Write-Host "AZURE_CLIENT_ID: $env:AZURE_CLIENT_ID"
Write-Host "GRAPH_MAILBOX_EMAIL: $env:GRAPH_MAILBOX_EMAIL"
