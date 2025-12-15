# Wallet Authenticator - Deployment Checklist

Use this checklist to ensure successful deployment of the Wallet Authenticator.

## Pre-Deployment

### Development Environment
- [ ] Java 11+ installed and configured
- [ ] Maven 3.6+ installed
- [ ] WSO2 Identity Server 5.11.0+ downloaded
- [ ] IDE configured (if needed for modifications)

### Code Review
- [ ] Reviewed WalletAuthenticator.java
- [ ] Reviewed WalletAuthenticatorServiceComponent.java
- [ ] Reviewed WalletAuthenticatorConstants.java
- [ ] Reviewed wallet-login.jsp
- [ ] Reviewed pom.xml dependencies

### Documentation Review
- [ ] Read README.md
- [ ] Read QUICK_START.md
- [ ] Read IMPLEMENTATION_SUMMARY.md
- [ ] Reviewed ARCHITECTURE.md diagrams

## Build Phase

### Compile & Package
- [ ] Navigate to authenticator directory
- [ ] Run: `mvn clean install`
- [ ] Build completed successfully (BUILD SUCCESS)
- [ ] JAR file generated in target/ directory
- [ ] No compilation errors
- [ ] No dependency resolution issues

### Verify Build Artifacts
- [ ] JAR file exists: `target/org.wso2.carbon.identity.wallet.authenticator-*.jar`
- [ ] JAR file size > 0 bytes
- [ ] Manifest file contains correct exports
- [ ] OSGi bundle headers present

## Deployment Phase

### WSO2 IS Preparation
- [ ] WSO2 IS installed at known location
- [ ] Set $IS_HOME environment variable
- [ ] WSO2 IS is NOT running (stop if running)
- [ ] Backup existing configuration (recommended)

### Deploy Authenticator JAR
- [ ] Copy JAR to: `$IS_HOME/repository/components/dropins/`
- [ ] Verify file copied successfully
- [ ] Check file permissions (should be readable)
- [ ] No old versions of the JAR in dropins folder

### Deploy UI Components
- [ ] Copy wallet-login.jsp to: `$IS_HOME/repository/deployment/server/webapps/authenticationendpoint/`
- [ ] Verify JSP file copied successfully
- [ ] Check file encoding (UTF-8)
- [ ] Verify OWASP Encoder library is available (should be by default)

### Start WSO2 IS
- [ ] Navigate to: `$IS_HOME/bin`
- [ ] Start server: `./wso2server.bat` (Windows) or `./wso2server.sh` (Linux/Mac)
- [ ] Wait for startup message: "WSO2 Carbon started in X sec"
- [ ] No ERROR logs during startup
- [ ] Server accessible at: https://localhost:9443/carbon

### Verify Bundle Activation
- [ ] Check logs for: "WalletAuthenticator bundle is activated successfully"
- [ ] No exceptions related to WalletAuthenticator
- [ ] Access OSGi console (optional): https://localhost:9443/carbon → Configure → OSGI Console
- [ ] Search for bundle: org.wso2.carbon.identity.wallet.authenticator
- [ ] Bundle status: ACTIVE

## Configuration Phase

### Enable Debug Logging (Optional but Recommended)
- [ ] Edit: `$IS_HOME/repository/conf/log4j2.properties`
- [ ] Add logger configuration for wallet authenticator
- [ ] Save and restart WSO2 IS
- [ ] Verify debug logs appear

### Create Identity Provider
- [ ] Login to Management Console: https://localhost:9443/carbon
- [ ] Username: admin
- [ ] Password: admin
- [ ] Navigate to: Identity Providers → Add
- [ ] Set Identity Provider Name: "WalletIDP"
- [ ] Set Display Name: "Wallet Login"
- [ ] Configuration saved successfully

### Configure Wallet Authenticator
- [ ] Expand: Federated Authenticators → Wallet Login Configuration
- [ ] Check: Enable ☑
- [ ] Check: Default ☑ (optional)
- [ ] Set WSO2 IS URL: https://localhost:9443 (or your actual URL)
- [ ] Set Custom Login Page (optional): /authenticationendpoint/wallet-login.jsp
- [ ] Set DCQL Query (optional): Custom credential query
- [ ] Click: Register
- [ ] No errors in console
- [ ] IDP appears in list

### Create Test Service Provider
- [ ] Navigate to: Service Providers → Add
- [ ] Service Provider Name: "WalletTestApp"
- [ ] Click: Register
- [ ] Expand: Inbound Authentication Configuration → OAuth/OpenID Connect Configuration
- [ ] Click: Configure
- [ ] Set Callback URL: http://localhost:8080/callback (or your app URL)
- [ ] Click: Add
- [ ] Note: Client ID and Client Secret
- [ ] Expand: Local & Outbound Authentication Configuration
- [ ] Select: Federated Authentication
- [ ] Check: WalletIDP
- [ ] Click: Update
- [ ] Configuration saved successfully

## Testing Phase

### Verify UI Components
- [ ] Direct access to JSP (for testing): https://localhost:9443/authenticationendpoint/wallet-login.jsp?authRequestUri=test
- [ ] Page loads without errors
- [ ] QR code displays
- [ ] No JavaScript console errors
- [ ] Responsive design works on mobile

### Test Authentication Flow
- [ ] Initiate login to test application
- [ ] Redirected to Wallet Login page
- [ ] QR code displays correctly
- [ ] Authorization request URI is correctly formatted
- [ ] Contains all required parameters (nonce, state, dcql_query, etc.)

### Test with Wallet Simulator (if available)
- [ ] Scan QR code with test wallet
- [ ] Wallet receives OpenID4VP request
- [ ] User approves credential sharing
- [ ] VP token sent back to WSO2 IS
- [ ] State validation passes
- [ ] User authenticated successfully
- [ ] Redirected to application

### Verify Logs
- [ ] Check: `$IS_HOME/repository/logs/wso2carbon.log`
- [ ] "Initiating Wallet authentication request" appears
- [ ] "Generated nonce and state for wallet authentication" appears
- [ ] "Processing Wallet authentication response" appears (after VP token received)
- [ ] "State validation successful" appears
- [ ] "Wallet authentication successful for user: [email]" appears
- [ ] No ERROR or EXCEPTION related to WalletAuthenticator

### Error Scenarios (Test each)
- [ ] Test with invalid state → Should show error
- [ ] Test with missing VP token → Should retry
- [ ] Test with expired session → Should show timeout
- [ ] Test with missing email claim → Should show error
- [ ] All errors logged appropriately
- [ ] User-friendly error messages displayed

## Production Readiness

### Security Enhancements (MUST DO before production)
- [ ] Implement VP token signature verification
- [ ] Implement nonce validation in VP token
- [ ] Implement token expiration checking
- [ ] Implement issuer validation
- [ ] Implement revocation status checking
- [ ] Public key resolution and caching implemented
- [ ] Rate limiting configured
- [ ] Session timeouts configured appropriately

### Performance Optimization
- [ ] Load testing completed
- [ ] Response times acceptable (< 2 seconds for full flow)
- [ ] No memory leaks observed
- [ ] Database connection pooling configured (if applicable)
- [ ] Caching strategy implemented for public keys

### Monitoring & Alerts
- [ ] Error monitoring configured
- [ ] Performance monitoring enabled
- [ ] Alerts for authentication failures
- [ ] Alerts for high error rates
- [ ] Log aggregation configured
- [ ] Dashboards created for metrics

### Documentation
- [ ] Deployment runbook created
- [ ] Troubleshooting guide available
- [ ] Configuration guide for operations team
- [ ] Rollback procedure documented
- [ ] Contact information for support

### Compliance
- [ ] Security review completed
- [ ] Privacy review completed
- [ ] Compliance requirements verified (GDPR, etc.)
- [ ] Audit logging configured
- [ ] Data retention policies defined

## Post-Deployment

### Validation
- [ ] Test authentication with real wallet application
- [ ] Test across different browsers
- [ ] Test on mobile devices
- [ ] Test under load (if expecting high volume)
- [ ] Verify all error scenarios handled gracefully

### Monitoring
- [ ] Check logs daily for first week
- [ ] Monitor authentication success/failure rates
- [ ] Monitor performance metrics
- [ ] User feedback collected
- [ ] Support tickets reviewed

### Maintenance
- [ ] Backup configuration
- [ ] Document any custom changes
- [ ] Update dependencies (security patches)
- [ ] Review and update documentation
- [ ] Plan for regular security reviews

## Rollback Plan

### If Issues Occur
- [ ] Procedure to stop WSO2 IS documented
- [ ] Procedure to remove JAR from dropins documented
- [ ] Procedure to restore previous configuration documented
- [ ] Alternative authentication method available
- [ ] Users notified of maintenance window (if needed)

### Rollback Steps (if needed)
1. [ ] Stop WSO2 IS
2. [ ] Remove: `$IS_HOME/repository/components/dropins/org.wso2.carbon.identity.wallet.authenticator-*.jar`
3. [ ] Remove: `$IS_HOME/repository/deployment/server/webapps/authenticationendpoint/wallet-login.jsp`
4. [ ] Clear OSGi cache (optional): Delete `$IS_HOME/repository/components/default/`
5. [ ] Start WSO2 IS
6. [ ] Verify system operational
7. [ ] Update IDP configuration to use alternative authenticator

## Sign-Off

### Development Team
- [ ] Code complete and tested
- [ ] Documentation complete
- [ ] Deployment artifacts ready
- Name: _________________ Date: _______

### Operations Team
- [ ] Deployment completed successfully
- [ ] Monitoring configured
- [ ] Runbook reviewed
- Name: _________________ Date: _______

### Security Team
- [ ] Security review completed
- [ ] No critical vulnerabilities
- [ ] Approved for production
- Name: _________________ Date: _______

### Product Owner
- [ ] Feature tested and approved
- [ ] Documentation reviewed
- [ ] Ready for release
- Name: _________________ Date: _______

---

## Quick Reference

### Key Files
- **JAR**: `org.wso2.carbon.identity.wallet.authenticator-*.jar`
- **JSP**: `wallet-login.jsp`
- **Logs**: `$IS_HOME/repository/logs/wso2carbon.log`

### Key Endpoints
- **Management Console**: https://localhost:9443/carbon
- **Wallet Login Page**: https://localhost:9443/authenticationendpoint/wallet-login.jsp

### Key Logs to Monitor
```
"WalletAuthenticator bundle is activated successfully"
"Initiating Wallet authentication request"
"State validation successful"
"Wallet authentication successful"
```

### Common Issues
1. **Bundle not active**: Check logs, verify JAR in correct location
2. **QR code not showing**: Check JSP location, browser console errors
3. **State mismatch**: Check session timeout, verify state handling
4. **Authentication fails**: Check VP token format, verify claim extraction

---

**Version**: 1.0  
**Last Updated**: December 15, 2025  
**Contact**: [Your Support Team]

**Notes**:
- Print this checklist for each deployment
- Check items as completed
- Document any deviations or issues
- Keep for audit purposes

