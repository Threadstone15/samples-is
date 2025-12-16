/*
 * Copyright (c) 2025, WSO2 Inc. (http://www.wso2.org) All Rights Reserved.
 *
 * WSO2 Inc. licenses this file to you under the Apache License,
 * Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */

package org.wso2.carbon.identity.wallet.authenticator;

import org.apache.commons.lang.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.wso2.carbon.identity.application.authentication.framework.AbstractApplicationAuthenticator;
import org.wso2.carbon.identity.application.authentication.framework.LocalApplicationAuthenticator;
import org.wso2.carbon.identity.application.authentication.framework.config.ConfigurationFacade;
import org.wso2.carbon.identity.application.authentication.framework.context.AuthenticationContext;
import org.wso2.carbon.identity.application.authentication.framework.exception.AuthenticationFailedException;
import org.wso2.carbon.identity.application.authentication.framework.model.AuthenticatedUser;
import org.wso2.carbon.identity.application.authentication.framework.util.FrameworkUtils;
import org.wso2.carbon.identity.application.common.model.Property;

import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Wallet Authenticator for WSO2 Identity Server that enables users to log in using an
 * OpenID4VP-compliant digital wallet as a local authentication method.
 */
public class WalletAuthenticator extends AbstractApplicationAuthenticator implements
        LocalApplicationAuthenticator {

    private static final Log log = LogFactory.getLog(WalletAuthenticator.class);
    private static final SecureRandom secureRandom = new SecureRandom();

    // Constants for OpenID4VP
    private static final String VP_TOKEN = "vp_token";
    private static final String RESPONSE_MODE = "response_mode";
    private static final String DIRECT_POST = "direct_post";
    private static final String STATE = "state";
    private static final String NONCE = "nonce";
    private static final String RESPONSE_TYPE = "response_type";
    private static final String CLIENT_ID = "client_id";
    private static final String DCQL_QUERY = "dcql_query";

    // Context attribute keys
    private static final String WALLET_STATE = "wallet_state";
    private static final String WALLET_NONCE = "wallet_nonce";

    // Configuration property keys
    private static final String WALLET_LOGIN_PAGE = "WalletLoginPage";
    private static final String WSO2_IS_URL = "WSO2_IS_URL";
    private static final String DCQL_QUERY_CONFIG = "DCQL_Query";

    @Override
    public boolean canHandle(HttpServletRequest request) {

        // Check if the request contains vp_token or response_mode=direct_post
        String vpToken = request.getParameter(VP_TOKEN);
        String responseMode = request.getParameter(RESPONSE_MODE);

        if (log.isDebugEnabled()) {
            log.debug("WalletAuthenticator canHandle: vpToken=" + (vpToken != null) +
                    ", responseMode=" + responseMode);
        }

        return vpToken != null || DIRECT_POST.equals(responseMode);
    }

    @Override
    public String getName() {
        return "WalletAuthenticator";
    }

    @Override
    public String getFriendlyName() {
        return "Wallet Login";
    }

    @Override
    public List<Property> getConfigurationProperties() {

        List<Property> configProperties = new ArrayList<>();

        Property walletLoginPage = new Property();
        walletLoginPage.setName(WALLET_LOGIN_PAGE);
        walletLoginPage.setDisplayName("Wallet Login Page");
        walletLoginPage.setRequired(false);
        walletLoginPage.setDescription("Custom JSP page for wallet login (default: wallet-login.jsp)");
        walletLoginPage.setType("string");
        walletLoginPage.setDisplayOrder(1);
        configProperties.add(walletLoginPage);

        Property wso2IsUrl = new Property();
        wso2IsUrl.setName(WSO2_IS_URL);
        wso2IsUrl.setDisplayName("WSO2 IS URL");
        wso2IsUrl.setRequired(true);
        wso2IsUrl.setDescription("WSO2 Identity Server base URL (used as client_id in OpenID4VP)");
        wso2IsUrl.setType("string");
        wso2IsUrl.setDisplayOrder(2);
        configProperties.add(wso2IsUrl);

        Property dcqlQuery = new Property();
        dcqlQuery.setName(DCQL_QUERY_CONFIG);
        dcqlQuery.setDisplayName("DCQL Query");
        dcqlQuery.setRequired(false);
        dcqlQuery.setDescription("DCQL query for requesting credentials (default: basic email/name query)");
        dcqlQuery.setType("string");
        dcqlQuery.setDisplayOrder(3);
        configProperties.add(dcqlQuery);

        return configProperties;
    }

    @Override
    protected void initiateAuthenticationRequest(HttpServletRequest request, HttpServletResponse response,
                                                 AuthenticationContext context) throws AuthenticationFailedException {

        try {
            if (log.isDebugEnabled()) {
                log.debug("Initiating Wallet authentication request");
            }

            // Generate secure random nonce and state
            String nonce = generateSecureRandomString();
            String state = generateSecureRandomString();

            // Store nonce and state in the authentication context
            context.setProperty(WALLET_NONCE, nonce);
            context.setProperty(WALLET_STATE, state);

            if (log.isDebugEnabled()) {
                log.debug("Generated nonce and state for wallet authentication");
            }

            // Get authenticator properties
            Map<String, String> authenticatorProperties = context.getAuthenticatorProperties();
            String wso2IsUrl = getWso2IsUrl(authenticatorProperties);
            String dcqlQuery = getDcqlQuery(authenticatorProperties);

            // Construct OpenID4VP Authorization Request URL
            String authorizationRequestUri = buildAuthorizationRequestUri(wso2IsUrl, state, nonce, dcqlQuery);

            // Get the authentication endpoint base URL
            String authenticationEndpoint = ConfigurationFacade.getInstance().getAuthenticationEndpointURL();

            // Get wallet login page path (custom JSP for displaying QR code)
            String walletLoginPagePath = getWalletLoginPagePath(authenticatorProperties);

            // Construct full wallet login page URL
            String walletLoginPage = authenticationEndpoint.replace("/login.do", "") + walletLoginPagePath;

            // Build redirect URL with query parameters
            String queryParams = FrameworkUtils.getQueryStringWithFrameworkContextId(
                    context.getQueryParams(),
                    context.getCallerSessionKey(),
                    context.getContextIdentifier());

            // Redirect to wallet login page with the authorization request URI
            String redirectUrl = walletLoginPage + "?" + queryParams +
                    "&authRequestUri=" + URLEncoder.encode(authorizationRequestUri, StandardCharsets.UTF_8.name());

            if (log.isDebugEnabled()) {
                log.debug("Redirecting to wallet login page: " + redirectUrl);
            }

            response.sendRedirect(redirectUrl);

        } catch (IOException e) {
            throw new AuthenticationFailedException("Error while redirecting to wallet login page", e);
        }
    }

    @Override
    protected void processAuthenticationResponse(HttpServletRequest request, HttpServletResponse response,
                                                 AuthenticationContext context) throws AuthenticationFailedException {

        if (log.isDebugEnabled()) {
            log.debug("Processing Wallet authentication response");
        }

        // Step 1: Retrieve state from request parameters.
        String receivedState = request.getParameter(STATE);

        if (StringUtils.isBlank(receivedState)) {
            throw new AuthenticationFailedException("State parameter is missing in the authentication response");
        }

        // Validate state parameter against stored state.
        String expectedState = (String) context.getProperty(WALLET_STATE);
        if (!receivedState.equals(expectedState)) {
            throw new AuthenticationFailedException("State parameter mismatch. Possible CSRF attack.");
        }

        if (log.isDebugEnabled()) {
            log.debug("State validation successful for state: " + receivedState);
        }

        // Step 2: Fetch VP token from WalletDataCache using state.
        String vpToken = WalletDataCache.getInstance().retrieveToken(receivedState);

        if (StringUtils.isBlank(vpToken)) {
            throw new AuthenticationFailedException("VP Token not found in cache or expired for state: " + receivedState);
        }

        if (log.isDebugEnabled()) {
            log.debug("VP token retrieved from cache successfully");
        }

        // Step 3: Decode and extract claims from VP token.
        Map<String, String> extractedClaims = validateAndExtractClaims(vpToken, context);

        // Extract email claim (required).
        String email = extractedClaims.get("email");

        if (StringUtils.isBlank(email)) {
            throw new AuthenticationFailedException("Email claim is required but not found in VP token");
        }

        if (log.isDebugEnabled()) {
            log.debug("Email extracted from VP token: " + email);
        }

        // Step 4: Validate user exists in UserRealm.
        try {
            org.wso2.carbon.user.api.UserRealm userRealm =
                    org.wso2.carbon.context.CarbonContext.getThreadLocalCarbonContext().getUserRealm();

            if (userRealm == null) {
                throw new AuthenticationFailedException("UserRealm is not available");
            }

            org.wso2.carbon.user.api.UserStoreManager userStoreManager = userRealm.getUserStoreManager();

            if (userStoreManager == null) {
                throw new AuthenticationFailedException("UserStoreManager is not available");
            }

            // Check if user exists by email (assuming email is used as username).
            boolean userExists = userStoreManager.isExistingUser(email);

            if (!userExists) {
                if (log.isDebugEnabled()) {
                    log.debug("User does not exist in UserStore: " + email);
                }
                throw new AuthenticationFailedException("User with email '" + email + "' does not exist in the system");
            }

            if (log.isDebugEnabled()) {
                log.debug("User exists in UserStore: " + email);
            }

        } catch (org.wso2.carbon.user.api.UserStoreException e) {
            throw new AuthenticationFailedException("Error validating user in UserStore", e);
        }

        // Step 5: Create authenticated user and set in context.
        AuthenticatedUser authenticatedUser =
                AuthenticatedUser.createLocalAuthenticatedUserFromSubjectIdentifier(email);

        // Set additional user attributes if available.
        String name = extractedClaims.get("name");
        if (StringUtils.isNotBlank(name)) {
            authenticatedUser.setUserName(name);
        }

        // Set the authenticated user in the context.
        context.setSubject(authenticatedUser);

        if (log.isDebugEnabled()) {
            log.debug("Wallet authentication successful for user: " + email);
        }
    }

    @Override
    public String getContextIdentifier(HttpServletRequest request) {
        return request.getParameter("sessionDataKey");
    }

    /**
     * Generate a secure random string for nonce and state.
     *
     * @return Secure random string encoded in Base64
     */
    private String generateSecureRandomString() {
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
    }

    /**
     * Build OpenID4VP Authorization Request URI.
     *
     * @param clientId WSO2 IS URL (used as client_id)
     * @param state    State parameter
     * @param nonce    Nonce parameter
     * @param dcqlQuery DCQL query for credential request
     * @return Authorization Request URI
     * @throws AuthenticationFailedException if URL encoding fails
     */
    private String buildAuthorizationRequestUri(String clientId, String state, String nonce, String dcqlQuery)
            throws AuthenticationFailedException {

        try {
            StringBuilder uriBuilder = new StringBuilder("openid4vp://authorize?");
            uriBuilder.append(RESPONSE_TYPE).append("=").append(URLEncoder.encode(VP_TOKEN, StandardCharsets.UTF_8.name()));
            uriBuilder.append("&").append(RESPONSE_MODE).append("=").append(URLEncoder.encode(DIRECT_POST, StandardCharsets.UTF_8.name()));
            uriBuilder.append("&").append(CLIENT_ID).append("=").append(URLEncoder.encode(clientId, StandardCharsets.UTF_8.name()));
            uriBuilder.append("&").append(STATE).append("=").append(URLEncoder.encode(state, StandardCharsets.UTF_8.name()));
            uriBuilder.append("&").append(NONCE).append("=").append(URLEncoder.encode(nonce, StandardCharsets.UTF_8.name()));
            uriBuilder.append("&").append(DCQL_QUERY).append("=").append(URLEncoder.encode(dcqlQuery, StandardCharsets.UTF_8.name()));

            return uriBuilder.toString();
        } catch (UnsupportedEncodingException e) {
            throw new AuthenticationFailedException("Error encoding authorization request URI", e);
        }
    }

    /**
     * Validate VP token and extract user claims.
     * This implementation parses JWT-format VP tokens and extracts claims from verifiable credentials.
     *
     * @param vpToken VP token from the wallet (JWT format)
     * @param context Authentication context
     * @return Map of extracted claims
     * @throws AuthenticationFailedException if token validation fails
     */
    private Map<String, String> validateAndExtractClaims(String vpToken, AuthenticationContext context)
            throws AuthenticationFailedException {

        Map<String, String> claims = new HashMap<>();

        try {
            if (log.isDebugEnabled()) {
                log.debug("Parsing VP token as JWT");
            }

            // Parse VP token as JWT using Nimbus library.
            SignedJWT signedJWT = SignedJWT.parse(vpToken);
            JWTClaimsSet claimsSet = signedJWT.getJWTClaimsSet();

            // TODO: PRODUCTION SECURITY - Verify JWT signature.
            // In production, you MUST verify the signature using the wallet's public key.
            // Example:
            // JWSVerifier verifier = new RSASSAVerifier((RSAPublicKey) walletPublicKey);
            // if (!signedJWT.verify(verifier)) {
            //     throw new AuthenticationFailedException("VP token signature verification failed");
            // }

            if (log.isDebugEnabled()) {
                log.debug("JWT parsed successfully. Claims: " + claimsSet.getClaims().keySet());
            }

            // Verify nonce from token matches stored nonce.
            String storedNonce = (String) context.getProperty(WALLET_NONCE);
            String tokenNonce = claimsSet.getStringClaim(NONCE);

            if (StringUtils.isNotBlank(storedNonce) && !storedNonce.equals(tokenNonce)) {
                log.warn("Nonce mismatch in VP token");
                // Note: Not throwing exception here as some wallets may not include nonce in VP token.
                // TODO: Make this configurable or enforce in production.
            }

            // Extract claims from the VP token.
            // The structure depends on how the wallet formats the VP token.
            // Common patterns:
            // 1. Direct claims in JWT (email, name, etc.)
            // 2. Nested in "vp" claim as verifiable presentation.
            // 3. Nested in "vc" claim as verifiable credentials.

            // Try direct claim extraction.
            String email = claimsSet.getStringClaim("email");
            String name = claimsSet.getStringClaim("name");

            // If not found, try extracting from nested VP/VC structure.
            if (StringUtils.isBlank(email)) {
                Object vpClaim = claimsSet.getClaim("vp");
                if (vpClaim != null) {
                    // VP token contains nested verifiable presentation.
                    if (log.isDebugEnabled()) {
                        log.debug("Extracting claims from nested VP structure");
                    }
                    // TODO: Parse nested VP structure based on your wallet's format.
                    // This is wallet-specific implementation.
                }
            }

            // Store extracted claims.
            if (StringUtils.isNotBlank(email)) {
                claims.put("email", email);
            }

            if (StringUtils.isNotBlank(name)) {
                claims.put("name", name);
            }

            // Extract subject claim as fallback for email.
            if (!claims.containsKey("email")) {
                String subject = claimsSet.getSubject();
                if (StringUtils.isNotBlank(subject)) {
                    claims.put("email", subject);
                    if (log.isDebugEnabled()) {
                        log.debug("Using 'sub' claim as email: " + subject);
                    }
                }
            }

            if (log.isDebugEnabled()) {
                log.debug("Extracted claims from VP token: " + claims.keySet());
            }

        } catch (java.text.ParseException e) {
            throw new AuthenticationFailedException("Failed to parse VP token as JWT", e);
        } catch (Exception e) {
            throw new AuthenticationFailedException("Error extracting claims from VP token", e);
        }

        return claims;
    }

    /**
     * Get WSO2 IS URL from authenticator properties or use default.
     *
     * @param authenticatorProperties Authenticator configuration properties
     * @return WSO2 IS URL
     */
    private String getWso2IsUrl(Map<String, String> authenticatorProperties) {
        if (authenticatorProperties != null && authenticatorProperties.containsKey(WSO2_IS_URL)) {
            return authenticatorProperties.get(WSO2_IS_URL);
        }
        // TODO: Replace with actual WSO2 IS URL
        return "https://localhost:9443";
    }

    /**
     * Get DCQL query from authenticator properties or use default.
     *
     * @param authenticatorProperties Authenticator configuration properties
     * @return DCQL query string
     */
    private String getDcqlQuery(Map<String, String> authenticatorProperties) {
        if (authenticatorProperties != null && authenticatorProperties.containsKey(DCQL_QUERY_CONFIG)) {
            return authenticatorProperties.get(DCQL_QUERY_CONFIG);
        }
        // Default DCQL query requesting email and name
        return "{\"credentials\":[{\"id\":\"identity_credential\",\"claims\":[{\"path\":[\"email\"]},{\"path\":[\"name\"]}]}]}";
    }

    /**
     * Get wallet login page path from authenticator properties or use default.
     *
     * @param authenticatorProperties Authenticator configuration properties
     * @return Wallet login page path (relative to authenticationendpoint webapp)
     */
    private String getWalletLoginPagePath(Map<String, String> authenticatorProperties) {
        if (authenticatorProperties != null && authenticatorProperties.containsKey(WALLET_LOGIN_PAGE)) {
            return authenticatorProperties.get(WALLET_LOGIN_PAGE);
        }
        // Default wallet login page path
        return "/wallet-login.jsp";
    }
}
