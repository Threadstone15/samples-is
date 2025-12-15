# Wallet Authenticator for WSO2 Identity Server

## Overview

The Wallet Authenticator is an OpenID4VP-compliant custom authenticator for WSO2 Identity Server that enables users to authenticate using digital wallets. This authenticator implements the OpenID for Verifiable Presentations (OpenID4VP) specification, allowing users to present verifiable credentials from their digital wallets for authentication.

## Features

- **OpenID4VP Compliance**: Implements the OpenID4VP specification for requesting and validating verifiable presentations
- **Secure Authentication**: Uses cryptographic nonces and state parameters for CSRF protection
- **Federated Authentication**: Implements `FederatedApplicationAuthenticator` interface, treating the wallet as an external identity provider
- **Configurable**: Supports custom configuration for client ID, DCQL queries, and login pages
- **QR Code Support**: Redirects to a custom JSP page for displaying QR codes for mobile wallet scanning

## Architecture

The authenticator follows WSO2 IS's authentication framework and consists of:

1. **WalletAuthenticator**: Main authenticator class that handles the authentication flow
2. **WalletAuthenticatorServiceComponent**: OSGi service component for registering the authenticator
3. **Configuration Properties**: Customizable settings for the authenticator

## Implementation Details

### Class Structure

- Extends: `AbstractApplicationAuthenticator`
- Implements: `FederatedApplicationAuthenticator`

### Key Methods

1. **getName()**: Returns "WalletAuthenticator"
2. **getFriendlyName()**: Returns "Wallet Login"
3. **canHandle()**: Returns true if request contains `vp_token` or `response_mode=direct_post`
4. **initiateAuthenticationRequest()**: Generates authorization request with:
   - Secure random `nonce` and `state`
   - OpenID4VP parameters (`response_type=vp_token`, `response_mode=direct_post`)
   - DCQL query for requesting credentials
   - Redirects to wallet login page with QR code
5. **processAuthenticationResponse()**: Validates VP token and extracts user claims

### OpenID4VP Authorization Request

The authenticator constructs an OpenID4VP authorization request with the following parameters:

```
openid4vp://authorize?
  response_type=vp_token
  &response_mode=direct_post
  &client_id=<WSO2_IS_URL>
  &state=<secure_random_state>
  &nonce=<secure_random_nonce>
  &dcql_query=<credential_query>
```

## Configuration Properties

The authenticator supports the following configuration properties:

| Property | Description | Required | Default |
|----------|-------------|----------|---------|
| WSO2_IS_URL | WSO2 IS base URL (used as client_id) | Yes | https://localhost:9443 |
| WalletLoginPage | Custom JSP page for wallet login | No | /authenticationendpoint/wallet-login.jsp |
| DCQL_Query | DCQL query for requesting credentials | No | Basic email/name query |

### Default DCQL Query

```json
{
  "credentials": [
    {
      "id": "identity_credential",
      "claims": [
        {"path": ["email"]},
        {"path": ["name"]}
      ]
    }
  ]
}
```

## Building the Authenticator

### Prerequisites

- Java 11 or higher
- Maven 3.6 or higher
- WSO2 Identity Server 5.11.0 or higher

### Build Steps

1. Navigate to the authenticator directory:
   ```bash
   cd authenticators/components/org.wso2.carbon.identity.wallet.authenticator
   ```

2. Build the project using Maven:
   ```bash
   mvn clean install
   ```

3. The built JAR file will be available at:
   ```
   target/org.wso2.carbon.identity.wallet.authenticator-<version>.jar
   ```

## Deployment

### Step 1: Deploy the Authenticator

1. Copy the built JAR file to WSO2 IS dropins directory:
   ```bash
   cp target/org.wso2.carbon.identity.wallet.authenticator-*.jar <IS_HOME>/repository/components/dropins/
   ```

2. Restart WSO2 Identity Server

### Step 2: Create Custom Login Page (Optional)

Create a custom JSP page for displaying the wallet QR code:

1. Create `wallet-login.jsp` in `<IS_HOME>/repository/deployment/server/webapps/authenticationendpoint/`

Sample JSP content:
```jsp
<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html>
<head>
    <title>Wallet Login</title>
    <script src="https://cdnjs.cloudflare.com/ajax/libs/qrcodejs/1.0.0/qrcode.min.js"></script>
</head>
<body>
    <h2>Scan QR Code with Your Wallet</h2>
    <div id="qrcode"></div>
    <script>
        const authRequestUri = "<%= request.getParameter("authRequestUri") %>";
        new QRCode(document.getElementById("qrcode"), authRequestUri);
    </script>
</body>
</html>
```

### Step 3: Configure the Authenticator in WSO2 IS

1. Log in to the WSO2 IS Management Console
2. Navigate to: **Identity Providers** > **Add**
3. Configure the Wallet Authenticator:
   - **Identity Provider Name**: WalletIDP
   - **Federated Authenticators** > **Wallet Login**
   - Set the required configuration properties:
     - WSO2 IS URL
     - Custom DCQL Query (if needed)
     - Custom Login Page (if created)

### Step 4: Configure Application

1. Navigate to **Service Providers** > **Your Application**
2. Expand **Local & Outbound Authentication Configuration**
3. Select **Federated Authentication** and choose **WalletIDP**
4. Update the application

## Usage Flow

1. User initiates login to an application integrated with WSO2 IS
2. User selects "Wallet Login" as the authentication method
3. WSO2 IS generates an OpenID4VP authorization request with nonce and state
4. User is redirected to the wallet login page displaying a QR code
5. User scans the QR code with their digital wallet application
6. Wallet requests user consent to share credentials
7. Wallet presents the verifiable presentation (VP) back to WSO2 IS via `direct_post`
8. Authenticator validates the VP token and extracts claims
9. User is authenticated and logged into the application

## Security Considerations

### Current Implementation

- ✅ Secure random generation for nonce and state
- ✅ State parameter validation (CSRF protection)
- ✅ HTTPS enforcement recommended for production

### TODO: Production Enhancements

The current implementation includes placeholders for production security features. Before deploying to production, implement:

1. **VP Token Verification**:
   ```java
   // TODO: Verify VP Token signature using wallet's public key
   // Validate token structure and claims
   // Check token expiration
   // Verify nonce matches the one stored in context
   ```

2. **Signature Verification**: Implement cryptographic verification of VP token signatures using the wallet's public key
3. **Token Validation**: Validate token structure, expiration, and issuer
4. **Nonce Verification**: Extract and verify nonce from VP token matches stored nonce
5. **Claim Extraction**: Parse JWT format VP tokens and extract claims from verifiable credentials

### Recommended Libraries

For production VP token verification, use:
- **Nimbus JOSE+JWT** (already included): For JWT parsing and signature verification
- **Verifiable Credentials Java Library**: For VC-specific operations

## Troubleshooting

### Enable Debug Logs

Add the following to `<IS_HOME>/repository/conf/log4j2.properties`:

```properties
logger.wallet-authenticator.name = org.wso2.carbon.identity.wallet.authenticator
logger.wallet-authenticator.level = DEBUG
```

### Common Issues

1. **Authenticator not appearing in IS console**:
   - Check if the JAR is deployed correctly in dropins folder
   - Check server logs for bundle activation errors
   - Verify OSGi bundle is active using OSGi console

2. **VP Token validation fails**:
   - Ensure nonce and state are properly stored and validated
   - Check wallet is using correct response_mode (direct_post)
   - Verify DCQL query matches wallet's capabilities

3. **QR code not displaying**:
   - Verify custom JSP page is deployed correctly
   - Check authRequestUri parameter is passed correctly
   - Ensure QR code library is loaded

## Dependencies

The authenticator depends on the following libraries:

- WSO2 Carbon Identity Framework (5.18.187+)
- Apache Commons Lang (2.6+)
- Apache Commons Logging (1.2+)
- Nimbus JOSE+JWT (9.31+)
- Apache Felix OSGi annotations (1.2.8+)

## Extension Points

### Custom VP Token Validation

Implement custom VP token validation by overriding the `extractClaimsFromVpToken()` method:

```java
@Override
protected Map<String, Object> extractClaimsFromVpToken(String vpToken, AuthenticationContext context) {
    // Your custom VP token validation logic
}
```

### Custom Claim Mapping

Customize how claims from the VP token are mapped to WSO2 IS user attributes:

```java
@Override
protected void processAuthenticationResponse(HttpServletRequest request, HttpServletResponse response,
                                             AuthenticationContext context) {
    // Custom claim mapping logic
}
```

## Testing

### Unit Testing

Run unit tests using Maven:
```bash
mvn test
```

### Integration Testing

1. Deploy the authenticator to a test WSO2 IS instance
2. Configure a test application with wallet authentication
3. Use a test wallet application or simulator to test the flow

### Test Wallet Apps

- **Test Wallet Simulator**: Create a simple app that generates test VP tokens
- **Mobile Wallet**: Use a real mobile wallet app for end-to-end testing

## Contributing

Contributions are welcome! Please follow these guidelines:

1. Fork the repository
2. Create a feature branch
3. Implement your changes with proper documentation
4. Add unit tests
5. Submit a pull request

## License

Copyright (c) 2025, WSO2 Inc. (http://www.wso2.org) All Rights Reserved.

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.

## References

- [OpenID for Verifiable Presentations](https://openid.net/specs/openid-4-verifiable-presentations-1_0.html)
- [WSO2 Identity Server Documentation](https://is.docs.wso2.com/)
- [WSO2 IS Custom Authenticator Development](https://is.docs.wso2.com/en/latest/develop/writing-a-custom-federated-authenticator/)
- [Verifiable Credentials Data Model](https://www.w3.org/TR/vc-data-model/)

## Support

For issues and questions:
- WSO2 IS Documentation: https://is.docs.wso2.com/
- WSO2 Support: https://wso2.com/support/
- GitHub Issues: Create an issue in this repository

## Version History

- **1.0.0** (2025-12-15): Initial release with OpenID4VP support
  - Basic wallet authentication flow
  - QR code display for mobile wallets
  - Configurable DCQL queries
  - OSGi bundle for WSO2 IS integration

