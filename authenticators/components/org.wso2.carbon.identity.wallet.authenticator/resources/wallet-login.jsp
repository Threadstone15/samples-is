<%--
  ~ Copyright (c) 2025, WSO2 Inc. (http://www.wso2.org) All Rights Reserved.
  ~
  ~ WSO2 Inc. licenses this file to you under the Apache License,
  ~ Version 2.0 (the "License"); you may not use this file except
  ~ in compliance with the License.
  ~ You may obtain a copy of the License at
  ~
  ~ http://www.apache.org/licenses/LICENSE-2.0
  ~
  ~ Unless required by applicable law or agreed to in writing,
  ~ software distributed under the License is distributed on an
  ~ "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
  ~ KIND, either express or implied.  See the License for the
  ~ specific language governing permissions and limitations
  ~ under the License.
  --%>

<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="org.owasp.encoder.Encode" %>

<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Wallet Login - WSO2 Identity Server</title>

    <!-- QR Code Library -->
    <script src="https://cdnjs.cloudflare.com/ajax/libs/qrcodejs/1.0.0/qrcode.min.js"></script>

    <style>
        body {
            font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;
            background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
            margin: 0;
            padding: 0;
            display: flex;
            justify-content: center;
            align-items: center;
            min-height: 100vh;
        }

        .container {
            background: white;
            border-radius: 15px;
            box-shadow: 0 10px 40px rgba(0, 0, 0, 0.2);
            padding: 40px;
            max-width: 500px;
            width: 90%;
            text-align: center;
        }

        .logo {
            margin-bottom: 20px;
        }

        h1 {
            color: #333;
            font-size: 28px;
            margin-bottom: 10px;
        }

        .subtitle {
            color: #666;
            font-size: 16px;
            margin-bottom: 30px;
        }

        .qr-container {
            background: #f9f9f9;
            border: 2px dashed #ddd;
            border-radius: 10px;
            padding: 30px;
            margin: 20px 0;
            display: inline-block;
        }

        #qrcode {
            display: inline-block;
        }

        #qrcode img {
            display: block;
            margin: 0 auto;
        }

        .instructions {
            margin-top: 20px;
            text-align: left;
            background: #f0f7ff;
            padding: 20px;
            border-radius: 10px;
            border-left: 4px solid #667eea;
        }

        .instructions h3 {
            margin-top: 0;
            color: #667eea;
            font-size: 18px;
        }

        .instructions ol {
            margin: 10px 0 0 20px;
            padding: 0;
        }

        .instructions li {
            margin: 8px 0;
            color: #555;
        }

        .loading {
            display: none;
            margin-top: 20px;
        }

        .spinner {
            border: 4px solid #f3f3f3;
            border-top: 4px solid #667eea;
            border-radius: 50%;
            width: 40px;
            height: 40px;
            animation: spin 1s linear infinite;
            margin: 0 auto;
        }

        @keyframes spin {
            0% { transform: rotate(0deg); }
            100% { transform: rotate(360deg); }
        }

        .status-message {
            margin-top: 15px;
            padding: 10px;
            border-radius: 5px;
            display: none;
        }

        .status-message.info {
            background: #e3f2fd;
            color: #1976d2;
            border: 1px solid #1976d2;
        }

        .status-message.success {
            background: #e8f5e9;
            color: #388e3c;
            border: 1px solid #388e3c;
        }

        .status-message.error {
            background: #ffebee;
            color: #d32f2f;
            border: 1px solid #d32f2f;
        }

        .alternative-login {
            margin-top: 30px;
            padding-top: 20px;
            border-top: 1px solid #eee;
        }

        .alternative-login a {
            color: #667eea;
            text-decoration: none;
            font-weight: 500;
        }

        .alternative-login a:hover {
            text-decoration: underline;
        }
    </style>
</head>
<body>
    <div class="container">
        <div class="logo">
            <svg width="50" height="50" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                <path d="M21 16V8C21 6.9 20.1 6 19 6H5C3.9 6 3 6.9 3 8V16C3 17.1 3.9 18 5 18H19C20.1 18 21 17.1 21 16Z" stroke="#667eea" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
                <path d="M7 6V4C7 2.9 7.9 2 9 2H15C16.1 2 17 2.9 17 4V6" stroke="#667eea" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
            </svg>
        </div>

        <h1>Login with Your Wallet</h1>
        <p class="subtitle">Scan the QR code with your digital wallet app</p>

        <div class="qr-container">
            <div id="qrcode"></div>
        </div>

        <div class="loading">
            <div class="spinner"></div>
            <p>Waiting for wallet response...</p>
        </div>

        <div class="status-message" id="statusMessage"></div>

        <div class="instructions">
            <h3>📱 How to Login:</h3>
            <ol>
                <li>Open your digital wallet application on your mobile device</li>
                <li>Tap the "Scan QR Code" or "Authenticate" option</li>
                <li>Point your camera at the QR code above</li>
                <li>Review and approve the credential sharing request</li>
                <li>Wait for automatic login completion</li>
            </ol>
        </div>

        <div class="alternative-login">
            <p>Don't have a wallet? <a href="javascript:history.back()">Use another login method</a></p>
        </div>
    </div>

    <script>
        // Get the authorization request URI from the request parameter
        var authRequestUri = "<%= Encode.forJavaScript(request.getParameter("authRequestUri")) %>";

        // Generate QR code
        if (authRequestUri && authRequestUri !== "null") {
            new QRCode(document.getElementById("qrcode"), {
                text: authRequestUri,
                width: 256,
                height: 256,
                colorDark : "#000000",
                colorLight : "#ffffff",
                correctLevel : QRCode.CorrectLevel.H
            });

            // Start polling for authentication status (optional - implement based on your needs)
            startAuthStatusPolling();
        } else {
            showStatus("error", "Error: Authorization request URI is missing. Please try again.");
        }

        function showStatus(type, message) {
            var statusDiv = document.getElementById("statusMessage");
            statusDiv.className = "status-message " + type;
            statusDiv.textContent = message;
            statusDiv.style.display = "block";
        }

        function startAuthStatusPolling() {
            // Show loading indicator
            document.querySelector(".loading").style.display = "block";
            showStatus("info", "Waiting for you to scan the QR code with your wallet...");

            // Optional: Implement polling to check authentication status
            // This would require a backend endpoint to check if the VP token has been received
            // For now, this is a placeholder

            // Example polling implementation (customize based on your needs):
            /*
            var pollInterval = setInterval(function() {
                fetch('/checkAuthStatus?sessionDataKey=<%= Encode.forJavaScript(request.getParameter("sessionDataKey")) %>')
                    .then(response => response.json())
                    .then(data => {
                        if (data.authenticated) {
                            clearInterval(pollInterval);
                            showStatus("success", "Authentication successful! Redirecting...");
                            // Redirect will be handled by the server
                        }
                    })
                    .catch(error => {
                        console.error('Polling error:', error);
                    });
            }, 2000); // Poll every 2 seconds

            // Stop polling after 5 minutes
            setTimeout(function() {
                clearInterval(pollInterval);
                showStatus("error", "Session timeout. Please try again.");
            }, 300000);
            */
        }

        // Refresh QR code on button click (optional feature)
        function refreshQRCode() {
            location.reload();
        }
    </script>
</body>
</html>

