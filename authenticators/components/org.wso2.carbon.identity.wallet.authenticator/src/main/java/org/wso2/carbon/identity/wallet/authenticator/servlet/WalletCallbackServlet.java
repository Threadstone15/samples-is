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

package org.wso2.carbon.identity.wallet.authenticator.servlet;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Servlet to handle wallet callback with VP token.
 * This endpoint receives the VP token from the wallet via direct_post response mode.
 */
public class WalletCallbackServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Log log = LogFactory.getLog(WalletCallbackServlet.class);

    private static final String VP_TOKEN_PARAM = "vp_token";
    private static final String STATE_PARAM = "state";
    private static final String PRESENTATION_SUBMISSION_PARAM = "presentation_submission";

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        log.info("Wallet callback received at /commonauth");

        try {
            // Extract VP token from request
            String vpToken = extractVpToken(request);
            String state = request.getParameter(STATE_PARAM);
            String presentationSubmission = request.getParameter(PRESENTATION_SUBMISSION_PARAM);

            if (vpToken == null || vpToken.isEmpty()) {
                log.error("VP token is missing in wallet callback");
                sendErrorResponse(response, "VP token is required");
                return;
            }

            log.info("Received VP token: " + vpToken.substring(0, Math.min(50, vpToken.length())) + "...");

            if (state != null) {
                log.info("Received state: " + state);
            } else {
                log.warn("State parameter not provided in callback");
            }

            // Extract sessionDataKey from state or request
            String sessionDataKey = extractSessionDataKey(request, state);

            if (sessionDataKey == null || sessionDataKey.isEmpty()) {
                log.error("SessionDataKey not found in request");
                sendErrorResponse(response, "SessionDataKey is required");
                return;
            }

            log.info("SessionDataKey: " + sessionDataKey);

            // Redirect back to commonauth with VP token for processing
            String redirectUrl = buildRedirectUrl(sessionDataKey, vpToken, state);

            log.info("Redirecting to commonauth: " + redirectUrl);
            response.sendRedirect(redirectUrl);

        } catch (Exception e) {
            log.error("Error processing wallet callback", e);
            sendErrorResponse(response, "Error processing wallet response: " + e.getMessage());
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Some wallets might use GET instead of POST
        log.info("Wallet callback received via GET at /commonauth");
        doPost(request, response);
    }

    /**
     * Extract VP token from request (handles both form data and JSON)
     */
    private String extractVpToken(HttpServletRequest request) throws IOException {
        String vpToken = request.getParameter(VP_TOKEN_PARAM);

        if (vpToken == null) {
            // Try to read from request body (JSON format)
            String contentType = request.getContentType();
            if (contentType != null && contentType.contains("application/json")) {
                BufferedReader reader = request.getReader();
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                String body = sb.toString();
                log.info("Request body: " + body);

                // Simple JSON parsing (you might want to use a proper JSON library)
                if (body.contains("\"vp_token\"")) {
                    int startIdx = body.indexOf("\"vp_token\"");
                    int colonIdx = body.indexOf(":", startIdx);
                    int valueStartIdx = body.indexOf("\"", colonIdx) + 1;
                    int valueEndIdx = body.indexOf("\"", valueStartIdx);
                    if (valueEndIdx > valueStartIdx) {
                        vpToken = body.substring(valueStartIdx, valueEndIdx);
                    }
                }
            }
        }

        return vpToken;
    }

    /**
     * Extract sessionDataKey from request or state parameter
     */
    private String extractSessionDataKey(HttpServletRequest request, String state) {
        // First try to get directly from request parameter
        String sessionDataKey = request.getParameter("sessionDataKey");

        if (sessionDataKey == null && state != null) {
            // Try to extract from state parameter
            // State format might be: "sessionDataKey:abc123" or just "abc123"
            if (state.contains("sessionDataKey:")) {
                String[] parts = state.split(":");
                if (parts.length >= 2) {
                    sessionDataKey = parts[1];
                }
            } else if (state.contains(":")) {
                // State might be the raw value
                String[] parts = state.split(":");
                sessionDataKey = parts[0];
            } else {
                // State itself might be the sessionDataKey
                sessionDataKey = state;
            }
        }

        return sessionDataKey;
    }

    /**
     * Build redirect URL to commonauth with VP token
     */
    private String buildRedirectUrl(String sessionDataKey, String vpToken, String state)
            throws IOException {
        StringBuilder url = new StringBuilder("/commonauth");
        url.append("?sessionDataKey=").append(URLEncoder.encode(sessionDataKey, StandardCharsets.UTF_8.name()));
        url.append("&").append(VP_TOKEN_PARAM).append("=").append(URLEncoder.encode(vpToken, StandardCharsets.UTF_8.name()));

        if (state != null && !state.isEmpty()) {
            url.append("&").append(STATE_PARAM).append("=").append(URLEncoder.encode(state, StandardCharsets.UTF_8.name()));
        }

        return url.toString();
    }

    /**
     * Send JSON error response
     */
    private void sendErrorResponse(HttpServletResponse response, String message) throws IOException {
        response.setContentType("application/json");
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        PrintWriter out = response.getWriter();
        out.print("{\"error\": \"" + message + "\"}");
        out.flush();
    }
}

