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

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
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

        // Extract vp_token and state from the request
        String vpToken = request.getParameter(VP_TOKEN);
        String receivedState = request.getParameter(STATE);

        if (StringUtils.isBlank(vpToken)) {
            throw new AuthenticationFailedException("VP Token is missing in the authentication response");
        }

        if (StringUtils.isBlank(receivedState)) {
            throw new AuthenticationFailedException("State parameter is missing in the authentication response");
        }

        // Validate state parameter
        String expectedState = (String) context.getProperty(WALLET_STATE);
        if (!receivedState.equals(expectedState)) {
            throw new AuthenticationFailedException("State parameter mismatch. Possible CSRF attack.");
        }

        if (log.isDebugEnabled()) {
            log.debug("State validation successful");
        }

        // TODO: Verify VP Token signature and extract claims
        // This is a placeholder for VP token verification logic
        // In production, you would:
        // 1. Verify the VP token signature using the wallet's public key
        // 2. Validate the token structure and claims
        // 3. Check token expiration
        // 4. Verify the nonce matches

        Map<String, Object> extractedClaims = extractClaimsFromVpToken(vpToken, context);

        // Map extracted claims to AuthenticatedUser
        String email = (String) extractedClaims.get("email");
        String name = (String) extractedClaims.get("name");

        if (StringUtils.isBlank(email)) {
            throw new AuthenticationFailedException("Email claim is required but not found in VP token");
        }

        // Create authenticated user with email as the identifier (local authentication)
        AuthenticatedUser authenticatedUser = AuthenticatedUser.createLocalAuthenticatedUserFromSubjectIdentifier(email);

        // Set additional user attributes
        if (StringUtils.isNotBlank(name)) {
            authenticatedUser.setUserName(name);
        }


        // Set the authenticated user in the context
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
     * Extract claims from the VP token.
     * This is a placeholder implementation. In production, implement proper VP token verification.
     *
     * @param vpToken VP token from the wallet
     * @param context Authentication context
     * @return Map of extracted claims
     * @throws AuthenticationFailedException if token parsing fails
     */
    private Map<String, Object> extractClaimsFromVpToken(String vpToken, AuthenticationContext context)
            throws AuthenticationFailedException {

        Map<String, Object> claims = new java.util.HashMap<>();

        // TODO: Implement actual VP token verification and claim extraction
        // This is a placeholder implementation
        // In production, you would:
        // 1. Parse the VP token (JWT format)
        // 2. Verify the signature
        // 3. Validate nonce matches the one stored in context
        // 4. Extract claims from the verifiable credentials

        try {
            // Placeholder: For now, just log that we received the token
            if (log.isDebugEnabled()) {
                log.debug("Extracting claims from VP token (placeholder implementation)");
            }

            // In a real implementation, parse JWT and extract claims
            // For now, return placeholder claims
            claims.put("email", "user@example.com");
            claims.put("name", "Wallet User");

            // Verify nonce from token matches stored nonce
            String storedNonce = (String) context.getProperty(WALLET_NONCE);
            // TODO: Extract nonce from VP token and compare with storedNonce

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

