# Wallet Authenticator - Quick Start Guide

This guide will help you quickly set up and test the Wallet Authenticator for WSO2 Identity Server.

## Prerequisites

- WSO2 Identity Server 5.11.0 or higher (running)
- Java 11+ and Maven 3.6+ installed
- Digital wallet application (or wallet simulator for testing)

## Quick Setup (5 minutes)

### Step 1: Build the Authenticator

```powershell
# Navigate to the authenticator directory
cd "C:\Users\udeepa gallage\Desktop\samples-is\authenticators\components\org.wso2.carbon.identity.wallet.authenticator"

# Build the project
mvn clean install -DskipTests
```

Expected output: `BUILD SUCCESS`

### Step 2: Deploy to WSO2 IS

```powershell
# Set your WSO2 IS home directory
$IS_HOME = "C:\path\to\wso2is-5.11.0"

# Copy the JAR file to dropins
Copy-Item "target\org.wso2.carbon.identity.wallet.authenticator-*.jar" "$IS_HOME\repository\components\dropins\"

# Copy the JSP page to authenticationendpoint
Copy-Item "resources\wallet-login.jsp" "$IS_HOME\repository\deployment\server\webapps\authenticationendpoint\"
```

### Step 3: Restart WSO2 IS

```powershell
# Stop WSO2 IS if running
# Then start WSO2 IS
cd $IS_HOME\bin
.\wso2server.bat
```

Wait for the message: `WSO2 Carbon started in X sec`

### Step 4: Configure Identity Provider

1. Open Management Console: `https://localhost:9443/carbon`
2. Login with admin credentials (admin/admin)
3. Navigate to: **Identity Providers** → **Add**
4. Configure:
   - **Identity Provider Name**: `WalletIDP`
   - **Display Name**: `Wallet Login`
5. Expand **Federated Authenticators** → **Wallet Login Configuration**
6. Check **Enable** and **Default**
7. Set **WSO2 IS URL**: `https://localhost:9443`
8. Click **Register**

### Step 5: Configure Service Provider

1. Navigate to: **Service Providers** → **Add**
2. **Service Provider Name**: `TestApp`
3. Click **Register**
4. Expand **Inbound Authentication Configuration** → **OAuth/OpenID Connect Configuration**
5. Click **Configure**
   - **Callback URL**: `http://localhost:8080/callback`
6. Click **Add**
7. Expand **Local & Outbound Authentication Configuration**
8. Select **Federated Authentication**
9. Check **WalletIDP**
10. Click **Update**

### Step 6: Test the Flow

1. Initiate login to TestApp
2. You should see the Wallet Login page with QR code
3. Scan with your wallet app
4. Approve credential sharing
5. You should be authenticated

## Testing Without a Real Wallet

For testing purposes, you can simulate the VP token response:

### Create Test VP Token

```java
// Sample test code to generate a test VP token
String testVpToken = "eyJhbGciOiJFUzI1NiIsInR5cCI6IkpXVCJ9..."; // Your test JWT
```

### Test Using Postman/curl

```powershell
# Simulate wallet response
curl -X POST "https://localhost:9443/commonauth" `
  -H "Content-Type: application/x-www-form-urlencoded" `
  -d "vp_token=YOUR_TEST_VP_TOKEN" `
  -d "state=YOUR_STATE_VALUE" `
  -d "sessionDataKey=YOUR_SESSION_DATA_KEY"
```

## Verify Installation

### Check Bundle Status

1. Access OSGi Console: `https://localhost:9443/carbon` → **Configure** → **OSGI Console**
2. Search for: `org.wso2.carbon.identity.wallet.authenticator`
3. Status should be: **ACTIVE**

### Check Logs

```powershell
# View WSO2 IS logs
Get-Content "$IS_HOME\repository\logs\wso2carbon.log" -Tail 50 -Wait
```

Look for: `WalletAuthenticator bundle is activated successfully`

### Enable Debug Logs

Edit `$IS_HOME\repository\conf\log4j2.properties`:

```properties
# Add these lines
logger.wallet-authenticator.name = org.wso2.carbon.identity.wallet.authenticator
logger.wallet-authenticator.level = DEBUG

# Update loggers list
loggers = ..., wallet-authenticator
```

Restart WSO2 IS to apply changes.

## Common Issues & Solutions

### Issue 1: Authenticator Not Visible

**Problem**: WalletAuthenticator doesn't appear in Identity Provider configuration

**Solution**:
```powershell
# Check if JAR is deployed
Test-Path "$IS_HOME\repository\components\dropins\org.wso2.carbon.identity.wallet.authenticator-*.jar"

# Check logs for errors
Select-String -Path "$IS_HOME\repository\logs\wso2carbon.log" -Pattern "WalletAuthenticator"
```

### Issue 2: QR Code Not Displaying

**Problem**: Wallet login page shows but no QR code

**Solution**:
- Verify `wallet-login.jsp` is in the correct location
- Check browser console for JavaScript errors
- Ensure QR code library is loading (check network tab)

### Issue 3: State Mismatch Error

**Problem**: "State parameter mismatch" error

**Solution**:
- Ensure the state parameter from the wallet matches the one stored
- Check if session is still valid (not expired)
- Verify the callback URL is correct

## Next Steps

Now that the basic setup is complete:

1. **Customize DCQL Query**: Modify the credential request query in the IDP configuration
2. **Implement VP Verification**: Add production-ready VP token verification logic
3. **Custom Branding**: Modify `wallet-login.jsp` to match your branding
4. **Add More Claims**: Extend the authenticator to extract additional claims
5. **Production Hardening**: Implement all TODOs in the code for security

## Configuration Options

### Advanced IDP Configuration

| Setting | Description | Default |
|---------|-------------|---------|
| WSO2_IS_URL | Base URL of WSO2 IS | https://localhost:9443 |
| WalletLoginPage | Custom JSP page path | /authenticationendpoint/wallet-login.jsp |
| DCQL_Query | Credential query JSON | Email & Name query |

### Customize DCQL Query Example

Request additional claims:

```json
{
  "credentials": [
    {
      "id": "identity_credential",
      "claims": [
        {"path": ["email"]},
        {"path": ["name"]},
        {"path": ["birthdate"]},
        {"path": ["address", "street_address"]},
        {"path": ["phone_number"]}
      ]
    }
  ]
}
```

## Development Mode Tips

### Hot Reload Changes

For development, use the following workflow:

1. Make code changes
2. Build: `mvn clean install -DskipTests`
3. Copy JAR to dropins
4. Restart WSO2 IS (or wait for hot deployment)

### Debug Mode

Start WSO2 IS in debug mode:

```powershell
cd $IS_HOME\bin
.\wso2server.bat --debug 5005
```

Connect your IDE debugger to port 5005.

## Resources

- [Full README](README.md) - Complete documentation
- [OpenID4VP Spec](https://openid.net/specs/openid-4-verifiable-presentations-1_0.html)
- [WSO2 IS Documentation](https://is.docs.wso2.com/)
- [Sample Wallet Login JSP](resources/wallet-login.jsp)

## Support

For issues or questions:
- Check the [Troubleshooting](README.md#troubleshooting) section
- Review WSO2 IS logs
- Open an issue in the repository

## Success Checklist

- [ ] Built the authenticator successfully
- [ ] Deployed JAR to dropins folder
- [ ] Deployed wallet-login.jsp
- [ ] Restarted WSO2 IS
- [ ] Created WalletIDP in Management Console
- [ ] Configured test Service Provider
- [ ] Tested the authentication flow
- [ ] Verified bundle is ACTIVE in OSGi console
- [ ] Checked logs for any errors

If all items are checked, you're ready to integrate with a real wallet application!

---

**Estimated Time**: 5-10 minutes for basic setup
**Difficulty**: Intermediate
**Prerequisites**: WSO2 IS experience recommended

