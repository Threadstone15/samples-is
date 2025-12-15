# Wallet Authenticator - Technical Architecture

## Component Diagram

```
┌─────────────────────────────────────────────────────────────────────────┐
│                    WSO2 Identity Server                                  │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                           │
│  ┌──────────────────────────────────────────────────────────────────┐  │
│  │              Authentication Framework                             │  │
│  │  ┌────────────────────────────────────────────────────────────┐  │  │
│  │  │     AbstractApplicationAuthenticator (Framework)           │  │  │
│  │  └──────────────────────┬─────────────────────────────────────┘  │  │
│  │                         │ extends                                 │  │
│  │  ┌──────────────────────▼─────────────────────────────────────┐  │  │
│  │  │          WalletAuthenticator                               │  │  │
│  │  │  ┌──────────────────────────────────────────────────────┐  │  │  │
│  │  │  │ - canHandle()                                        │  │  │  │
│  │  │  │ - initiateAuthenticationRequest()                   │  │  │  │
│  │  │  │ - processAuthenticationResponse()                   │  │  │  │
│  │  │  │ - getName() / getFriendlyName()                     │  │  │  │
│  │  │  │ - getConfigurationProperties()                      │  │  │  │
│  │  │  └──────────────────────────────────────────────────────┘  │  │  │
│  │  │                         │                                   │  │  │
│  │  │                         │ uses                              │  │  │
│  │  │                         ▼                                   │  │  │
│  │  │  ┌──────────────────────────────────────────────────────┐  │  │  │
│  │  │  │   WalletAuthenticatorConstants                      │  │  │  │
│  │  │  │   - Protocol Parameters                             │  │  │  │
│  │  │  │   - Configuration Keys                              │  │  │  │
│  │  │  │   - Error/Log Messages                              │  │  │  │
│  │  │  └──────────────────────────────────────────────────────┘  │  │  │
│  │  └────────────────────────────────────────────────────────────┘  │  │
│  │                                                                   │  │
│  │  ┌────────────────────────────────────────────────────────────┐  │  │
│  │  │   WalletAuthenticatorServiceComponent (OSGi)             │  │  │
│  │  │   - activate()                                            │  │  │
│  │  │   - deactivate()                                          │  │  │
│  │  │   - registerService()                                     │  │  │
│  │  └────────────────────────────────────────────────────────────┘  │  │
│  └──────────────────────────────────────────────────────────────────┘  │
│                                                                           │
│  ┌──────────────────────────────────────────────────────────────────┐  │
│  │              Authentication Endpoint (JSP)                        │  │
│  │  ┌────────────────────────────────────────────────────────────┐  │  │
│  │  │   wallet-login.jsp                                         │  │  │
│  │  │   - Display QR Code                                        │  │  │
│  │  │   - Show Instructions                                      │  │  │
│  │  │   - Handle UI                                              │  │  │
│  │  └────────────────────────────────────────────────────────────┘  │  │
│  └──────────────────────────────────────────────────────────────────┘  │
│                                                                           │
└─────────────────────────────────────────────────────────────────────────┘
```

## Sequence Diagram - Authentication Flow

```
User          Browser       WSO2 IS        WalletAuthenticator    Wallet App
 │               │              │                   │                  │
 │ Login Request │              │                   │                  │
 │──────────────►│              │                   │                  │
 │               │ Initiate Auth│                   │                  │
 │               │─────────────►│                   │                  │
 │               │              │ canHandle()?      │                  │
 │               │              │──────────────────►│                  │
 │               │              │ false (no VP yet) │                  │
 │               │              │◄──────────────────│                  │
 │               │              │                   │                  │
 │               │              │ initiateAuthRequest()                │
 │               │              │──────────────────►│                  │
 │               │              │                   │                  │
 │               │              │        Generate nonce & state        │
 │               │              │                   │                  │
 │               │              │        Build OpenID4VP Request       │
 │               │              │                   │                  │
 │               │ Redirect to  │                   │                  │
 │               │ wallet-login.jsp                 │                  │
 │               │◄─────────────│◄──────────────────│                  │
 │               │              │                   │                  │
 │ Display QR    │              │                   │                  │
 │◄──────────────│              │                   │                  │
 │               │              │                   │                  │
 │ Scan QR Code  │              │                   │                  │
 │───────────────┼──────────────┼───────────────────┼─────────────────►│
 │               │              │                   │                  │
 │               │              │                   │   Parse Request  │
 │               │              │                   │   Request Consent│
 │               │              │                   │                  │
 │ Approve       │              │                   │                  │
 │───────────────┼──────────────┼───────────────────┼─────────────────►│
 │               │              │                   │                  │
 │               │              │                   │   Create VP Token│
 │               │              │                   │                  │
 │               │              │ POST VP Token     │                  │
 │               │              │ (direct_post)     │                  │
 │               │              │◄──────────────────┼──────────────────│
 │               │              │                   │                  │
 │               │              │ canHandle()?      │                  │
 │               │              │──────────────────►│                  │
 │               │              │ true (VP present) │                  │
 │               │              │◄──────────────────│                  │
 │               │              │                   │                  │
 │               │              │ processAuthResponse()                │
 │               │              │──────────────────►│                  │
 │               │              │                   │                  │
 │               │              │        Validate state                │
 │               │              │        Verify VP token               │
 │               │              │        Extract claims                │
 │               │              │        Set AuthenticatedUser         │
 │               │              │                   │                  │
 │               │              │ Auth Success      │                  │
 │               │              │◄──────────────────│                  │
 │               │              │                   │                  │
 │               │ Redirect to  │                   │                  │
 │               │ Application  │                   │                  │
 │◄──────────────│◄─────────────│                   │                  │
 │               │              │                   │                  │
```

## Data Flow - OpenID4VP Request

```
┌──────────────────────────────────────────────────────────────────────┐
│ Step 1: Generate OpenID4VP Authorization Request                     │
└──────────────────────────────────────────────────────────────────────┘
                                │
                                ▼
        ┌───────────────────────────────────────┐
        │  Generate Secure Random Values        │
        │  - nonce: 32 bytes → Base64URL        │
        │  - state: 32 bytes → Base64URL        │
        └───────────────────────────────────────┘
                                │
                                ▼
        ┌───────────────────────────────────────┐
        │  Store in AuthenticationContext       │
        │  - context.setProperty("wallet_nonce")│
        │  - context.setProperty("wallet_state")│
        └───────────────────────────────────────┘
                                │
                                ▼
        ┌───────────────────────────────────────┐
        │  Build Authorization Request URI      │
        │  openid4vp://authorize?               │
        │    response_type=vp_token             │
        │    &response_mode=direct_post         │
        │    &client_id=<WSO2_IS_URL>           │
        │    &state=<state>                     │
        │    &nonce=<nonce>                     │
        │    &dcql_query=<credential_query>     │
        └───────────────────────────────────────┘
                                │
                                ▼
        ┌───────────────────────────────────────┐
        │  Redirect to wallet-login.jsp         │
        │  with authRequestUri parameter        │
        └───────────────────────────────────────┘
                                │
                                ▼
        ┌───────────────────────────────────────┐
        │  Display QR Code (JSP)                │
        │  - Generate QR from authRequestUri    │
        │  - Show instructions to user          │
        └───────────────────────────────────────┘
```

## Data Flow - VP Token Response

```
┌──────────────────────────────────────────────────────────────────────┐
│ Step 2: Process VP Token Response                                    │
└──────────────────────────────────────────────────────────────────────┘
                                │
                                ▼
        ┌───────────────────────────────────────┐
        │  Wallet App Sends Response            │
        │  POST /commonauth                     │
        │    vp_token=<JWT_TOKEN>               │
        │    state=<state_value>                │
        └───────────────────────────────────────┘
                                │
                                ▼
        ┌───────────────────────────────────────┐
        │  canHandle() Check                    │
        │  - Check if vp_token parameter exists │
        │  - Return true                        │
        └───────────────────────────────────────┘
                                │
                                ▼
        ┌───────────────────────────────────────┐
        │  processAuthenticationResponse()      │
        └───────────────────────────────────────┘
                                │
                                ▼
        ┌───────────────────────────────────────┐
        │  Validate State Parameter             │
        │  - Get stored state from context      │
        │  - Compare with received state        │
        │  - Throw exception if mismatch        │
        └───────────────────────────────────────┘
                                │
                                ▼
        ┌───────────────────────────────────────┐
        │  Verify VP Token (TODO)               │
        │  - Parse JWT                          │
        │  - Verify signature                   │
        │  - Check nonce                        │
        │  - Validate expiration                │
        └───────────────────────────────────────┘
                                │
                                ▼
        ┌───────────────────────────────────────┐
        │  Extract Claims                       │
        │  - email (required)                   │
        │  - name                               │
        │  - other claims                       │
        └───────────────────────────────────────┘
                                │
                                ▼
        ┌───────────────────────────────────────┐
        │  Create AuthenticatedUser             │
        │  - Set subject identifier (email)     │
        │  - Add user attributes                │
        │  - Set in context                     │
        └───────────────────────────────────────┘
                                │
                                ▼
        ┌───────────────────────────────────────┐
        │  Framework Completes Authentication   │
        │  - Redirect to application            │
        └───────────────────────────────────────┘
```

## Class Relationships

```
AbstractApplicationAuthenticator (WSO2 Framework)
        ▲
        │ extends
        │
┌───────┴──────────────────────────────────────────┐
│                                                   │
│           WalletAuthenticator                     │
│                                                   │
│  Implements:                                      │
│  - FederatedApplicationAuthenticator              │
│                                                   │
│  Uses:                                            │
│  - WalletAuthenticatorConstants                   │
│  - SecureRandom                                   │
│  - Base64                                         │
│  - AuthenticationContext                          │
│  - AuthenticatedUser                              │
│                                                   │
└───────────────────────────────────────────────────┘
```

## Configuration Hierarchy

```
Identity Provider (Management Console)
    │
    ├─── Identity Provider Name: "WalletIDP"
    │
    └─── Federated Authenticators
         │
         └─── Wallet Login Configuration
              │
              ├─── Enable ☑
              ├─── Default ☑
              │
              └─── Properties
                   ├─── WSO2_IS_URL: "https://localhost:9443"
                   ├─── WalletLoginPage: "/authenticationendpoint/wallet-login.jsp"
                   └─── DCQL_Query: "{...}"
```

## State Management

```
AuthenticationContext (Thread-safe)
    │
    ├─── Property: "wallet_nonce" → String (Base64URL, 32 bytes)
    │    └─── Used for: VP token validation
    │
    ├─── Property: "wallet_state" → String (Base64URL, 32 bytes)
    │    └─── Used for: CSRF protection
    │
    └─── Property: "subject" → AuthenticatedUser
         └─── Set after successful authentication
```

## Security Layers

```
┌─────────────────────────────────────────────────┐
│ Layer 1: Transport Security                     │
│ - HTTPS enforcement                             │
│ - TLS 1.2+                                      │
└─────────────────────────────────────────────────┘
                    │
                    ▼
┌─────────────────────────────────────────────────┐
│ Layer 2: Request Integrity                      │
│ - State parameter (CSRF protection)             │
│ - Secure random generation                      │
└─────────────────────────────────────────────────┘
                    │
                    ▼
┌─────────────────────────────────────────────────┐
│ Layer 3: Token Validation (TODO)                │
│ - VP token signature verification               │
│ - Nonce validation                              │
│ - Expiration check                              │
└─────────────────────────────────────────────────┘
                    │
                    ▼
┌─────────────────────────────────────────────────┐
│ Layer 4: Claim Validation                       │
│ - Required claims check (email)                 │
│ - Claim format validation                       │
└─────────────────────────────────────────────────┘
```

## Deployment Architecture

```
┌────────────────────────────────────────────────────────────────┐
│                    WSO2 IS Server                               │
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │  OSGI Container                                          │  │
│  │                                                          │  │
│  │  ┌────────────────────────────────────────────────────┐  │  │
│  │  │  Bundle: org.wso2.carbon.identity.wallet.          │  │  │
│  │  │          authenticator-1.0.0.jar                   │  │  │
│  │  │                                                    │  │  │
│  │  │  Status: ACTIVE                                   │  │  │
│  │  │  Location: dropins/                               │  │  │
│  │  └────────────────────────────────────────────────────┘  │  │
│  │                                                          │  │
│  │  Registered Services:                                    │  │
│  │  - ApplicationAuthenticator                              │  │
│  │    (WalletAuthenticator)                                 │  │
│  └──────────────────────────────────────────────────────────┘  │
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │  Web Application: authenticationendpoint                 │  │
│  │                                                          │  │
│  │  Location: webapps/authenticationendpoint/              │  │
│  │  - wallet-login.jsp                                     │  │
│  └──────────────────────────────────────────────────────────┘  │
└────────────────────────────────────────────────────────────────┘
```

## Error Handling Flow

```
                    ┌─────────────┐
                    │  Exception  │
                    └──────┬──────┘
                           │
        ┌──────────────────┼──────────────────┐
        │                  │                  │
        ▼                  ▼                  ▼
┌───────────────┐  ┌──────────────┐  ┌──────────────┐
│  IOException  │  │   State      │  │   VP Token   │
│  (Redirect)   │  │   Mismatch   │  │   Invalid    │
└───────┬───────┘  └──────┬───────┘  └──────┬───────┘
        │                  │                  │
        │                  │                  │
        └──────────────────┼──────────────────┘
                           │
                           ▼
        ┌──────────────────────────────────┐
        │  AuthenticationFailedException   │
        └──────────────────┬───────────────┘
                           │
                           ▼
        ┌──────────────────────────────────┐
        │  Framework Error Handler         │
        │  - Log error                     │
        │  - Show error page               │
        │  - Retry option                  │
        └──────────────────────────────────┘
```

---

**Legend**:
- `│ ▼ ─ └ ┌` : Flow/hierarchy indicators
- `☑` : Checkbox/enabled
- `→` : Data transformation
- `◄ ►` : Bidirectional communication


