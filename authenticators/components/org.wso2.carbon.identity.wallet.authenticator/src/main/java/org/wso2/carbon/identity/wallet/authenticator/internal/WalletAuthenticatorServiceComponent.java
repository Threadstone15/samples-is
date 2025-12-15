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

package org.wso2.carbon.identity.wallet.authenticator.internal;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.wso2.carbon.identity.application.authentication.framework.ApplicationAuthenticator;
import org.wso2.carbon.identity.wallet.authenticator.WalletAuthenticator;

/**
 * OSGi Service Component for WalletAuthenticator.
 * This class registers the WalletAuthenticator as an ApplicationAuthenticator service in the OSGi runtime.
 */
@Component(
        name = "wallet.authenticator.component",
        immediate = true)
public class WalletAuthenticatorServiceComponent {

    private static final Log log = LogFactory.getLog(WalletAuthenticatorServiceComponent.class);

    /**
     * Activate method called when the OSGi bundle is started.
     * Registers the WalletAuthenticator as an ApplicationAuthenticator service.
     *
     * @param ctxt OSGi component context
     */
    @Activate
    protected void activate(ComponentContext ctxt) {

        try {
            WalletAuthenticator walletAuthenticator = new WalletAuthenticator();
            ctxt.getBundleContext().registerService(ApplicationAuthenticator.class.getName(),
                    walletAuthenticator, null);
            if (log.isDebugEnabled()) {
                log.debug("WalletAuthenticator bundle is activated successfully");
            }
        } catch (Throwable e) {
            log.error("WalletAuthenticator bundle activation failed", e);
        }
    }

    /**
     * Deactivate method called when the OSGi bundle is stopped.
     *
     * @param ctxt OSGi component context
     */
    @Deactivate
    protected void deactivate(ComponentContext ctxt) {

        if (log.isDebugEnabled()) {
            log.debug("WalletAuthenticator bundle is deactivated");
        }
    }
}

