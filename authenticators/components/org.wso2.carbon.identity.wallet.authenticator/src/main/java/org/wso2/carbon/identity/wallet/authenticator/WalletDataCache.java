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

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Singleton cache for storing VP tokens received from wallet responses.
 * This class acts as a bridge between the WalletResponseServlet and WalletAuthenticator.
 */
public class WalletDataCache {

    private static final Log log = LogFactory.getLog(WalletDataCache.class);
    private static volatile WalletDataCache instance;
    private final ConcurrentHashMap<String, TokenData> tokenCache;
    private static final long TOKEN_EXPIRY_TIME_MILLIS = TimeUnit.MINUTES.toMillis(5); // 5 minutes expiry.

    /**
     * Private constructor for singleton pattern.
     */
    private WalletDataCache() {
        tokenCache = new ConcurrentHashMap<>();
        if (log.isDebugEnabled()) {
            log.debug("WalletDataCache initialized");
        }
    }

    /**
     * Get the singleton instance of WalletDataCache.
     *
     * @return WalletDataCache instance
     */
    public static WalletDataCache getInstance() {
        if (instance == null) {
            synchronized (WalletDataCache.class) {
                if (instance == null) {
                    instance = new WalletDataCache();
                }
            }
        }
        return instance;
    }

    /**
     * Store VP token associated with a state parameter.
     *
     * @param state   The state parameter from the authorization request
     * @param vpToken The VP token received from the wallet
     */
    public void storeToken(String state, String vpToken) {
        if (state == null || vpToken == null) {
            log.warn("Attempted to store null state or vpToken");
            return;
        }

        TokenData tokenData = new TokenData(vpToken, System.currentTimeMillis());
        tokenCache.put(state, tokenData);

        if (log.isDebugEnabled()) {
            log.debug("VP token stored for state: " + state);
        }

        // Clean up expired tokens.
        cleanupExpiredTokens();
    }

    /**
     * Retrieve and remove VP token associated with a state parameter.
     *
     * @param state The state parameter from the authorization request
     * @return The VP token, or null if not found or expired
     */
    public String retrieveToken(String state) {
        if (state == null) {
            log.warn("Attempted to retrieve token with null state");
            return null;
        }

        TokenData tokenData = tokenCache.remove(state);

        if (tokenData == null) {
            if (log.isDebugEnabled()) {
                log.debug("No VP token found for state: " + state);
            }
            return null;
        }

        // Check if token has expired.
        long currentTime = System.currentTimeMillis();
        if (currentTime - tokenData.getTimestamp() > TOKEN_EXPIRY_TIME_MILLIS) {
            log.warn("VP token expired for state: " + state);
            return null;
        }

        if (log.isDebugEnabled()) {
            log.debug("VP token retrieved for state: " + state);
        }

        return tokenData.getVpToken();
    }

    /**
     * Clean up expired tokens from the cache.
     */
    private void cleanupExpiredTokens() {
        long currentTime = System.currentTimeMillis();
        tokenCache.entrySet().removeIf(entry -> {
            boolean isExpired = currentTime - entry.getValue().getTimestamp() > TOKEN_EXPIRY_TIME_MILLIS;
            if (isExpired && log.isDebugEnabled()) {
                log.debug("Removing expired token for state: " + entry.getKey());
            }
            return isExpired;
        });
    }

    /**
     * Clear all tokens from the cache.
     */
    public void clear() {
        tokenCache.clear();
        if (log.isDebugEnabled()) {
            log.debug("WalletDataCache cleared");
        }
    }

    /**
     * Get the current cache size.
     *
     * @return Number of tokens in cache
     */
    public int size() {
        return tokenCache.size();
    }

    /**
     * Inner class to hold token data with timestamp.
     */
    private static class TokenData {
        private final String vpToken;
        private final long timestamp;

        /**
         * Constructor for TokenData.
         *
         * @param vpToken   The VP token
         * @param timestamp The timestamp when token was stored
         */
        public TokenData(String vpToken, long timestamp) {
            this.vpToken = vpToken;
            this.timestamp = timestamp;
        }

        /**
         * Get the VP token.
         *
         * @return VP token
         */
        public String getVpToken() {
            return vpToken;
        }

        /**
         * Get the timestamp.
         *
         * @return Timestamp
         */
        public long getTimestamp() {
            return timestamp;
        }
    }
}

