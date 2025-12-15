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

/**
 * Constants for Wallet Authenticator.
 */
public class WalletAuthenticatorConstants {

    // OpenID4VP Protocol Parameters
    public static final String VP_TOKEN = "vp_token";
    public static final String RESPONSE_MODE = "response_mode";
    public static final String DIRECT_POST = "direct_post";
    public static final String STATE = "state";
    public static final String NONCE = "nonce";
    public static final String RESPONSE_TYPE = "response_type";
    public static final String CLIENT_ID = "client_id";
    public static final String DCQL_QUERY = "dcql_query";
    public static final String PRESENTATION_DEFINITION = "presentation_definition";

    // Context Attribute Keys
    public static final String WALLET_STATE = "wallet_state";
    public static final String WALLET_NONCE = "wallet_nonce";
    public static final String WALLET_REQUEST_URI = "wallet_request_uri";

    // Configuration Property Keys
    public static final String WALLET_LOGIN_PAGE = "WalletLoginPage";
    public static final String WSO2_IS_URL = "WSO2_IS_URL";
    public static final String DCQL_QUERY_CONFIG = "DCQL_Query";
    public static final String PRESENTATION_DEFINITION_CONFIG = "PresentationDefinition";
    public static final String VERIFICATION_METHOD = "VerificationMethod";

    // Default Values
    public static final String DEFAULT_WALLET_LOGIN_PAGE = "/authenticationendpoint/wallet-login.jsp";
    public static final String DEFAULT_WSO2_IS_URL = "https://localhost:9443";
    public static final String DEFAULT_DCQL_QUERY =
            "{\"credentials\":[{\"id\":\"identity_credential\",\"claims\":[{\"path\":[\"email\"]},{\"path\":[\"name\"]}]}]}";

    // OpenID4VP URI Scheme
    public static final String OPENID4VP_URI_SCHEME = "openid4vp://authorize";

    // Claim Names
    public static final String EMAIL_CLAIM = "email";
    public static final String NAME_CLAIM = "name";
    public static final String GIVEN_NAME_CLAIM = "given_name";
    public static final String FAMILY_NAME_CLAIM = "family_name";
    public static final String SUBJECT_CLAIM = "sub";

    // Error Messages
    public static final String ERROR_MISSING_VP_TOKEN = "VP Token is missing in the authentication response";
    public static final String ERROR_MISSING_STATE = "State parameter is missing in the authentication response";
    public static final String ERROR_STATE_MISMATCH = "State parameter mismatch. Possible CSRF attack.";
    public static final String ERROR_MISSING_EMAIL = "Email claim is required but not found in VP token";
    public static final String ERROR_VP_TOKEN_VERIFICATION = "Error verifying VP token";
    public static final String ERROR_INVALID_VP_TOKEN = "Invalid VP token format";
    public static final String ERROR_REDIRECT = "Error while redirecting to wallet login page";
    public static final String ERROR_URL_ENCODING = "Error encoding authorization request URI";

    // Log Messages
    public static final String LOG_INITIATE_AUTH = "Initiating Wallet authentication request";
    public static final String LOG_PROCESS_AUTH = "Processing Wallet authentication response";
    public static final String LOG_STATE_VALIDATED = "State validation successful";
    public static final String LOG_AUTH_SUCCESS = "Wallet authentication successful for user: %s";
    public static final String LOG_CAN_HANDLE = "WalletAuthenticator canHandle: vpToken=%s, responseMode=%s";
    public static final String LOG_GENERATED_STATE_NONCE = "Generated nonce and state for wallet authentication";
    public static final String LOG_REDIRECTING = "Redirecting to wallet login page: %s";
    public static final String LOG_EXTRACTING_CLAIMS = "Extracting claims from VP token";

    // Security Settings
    public static final int NONCE_LENGTH = 32; // bytes
    public static final int STATE_LENGTH = 32; // bytes

    private WalletAuthenticatorConstants() {
        // Private constructor to prevent instantiation
    }
}

