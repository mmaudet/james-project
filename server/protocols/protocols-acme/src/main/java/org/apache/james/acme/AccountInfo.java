/****************************************************************
 * Licensed to the Apache Software Foundation (ASF) under one   *
 * or more contributor license agreements.  See the NOTICE file *
 * distributed with this work for additional information        *
 * regarding copyright ownership.  The ASF licenses this file   *
 * to you under the Apache License, Version 2.0 (the            *
 * "License"); you may not use this file except in compliance   *
 * with the License.  You may obtain a copy of the License at   *
 *                                                              *
 *   http://www.apache.org/licenses/LICENSE-2.0                 *
 *                                                              *
 * Unless required by applicable law or agreed to in writing,   *
 * software distributed under the License is distributed on an  *
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY       *
 * KIND, either express or implied.  See the License for the    *
 * specific language governing permissions and limitations      *
 * under the License.                                           *
 ****************************************************************/
package org.apache.james.acme;

import java.net.URL;
import java.security.KeyPair;

/**
 * Account information from ACME server.
 * <p>
 * This record holds the essential information about an ACME account,
 * including the account URL, key pair, and current status.
 * </p>
 *
 * @param accountUrl the URL identifying this account on the ACME server
 * @param keyPair the key pair used for signing requests to the ACME server
 * @param status the current account status (e.g., "valid", "deactivated")
 */
public record AccountInfo(
    URL accountUrl,
    KeyPair keyPair,
    String status
) {
    /**
     * Check if the account is in a valid state for certificate operations.
     *
     * @return true if the account status is "valid"
     */
    public boolean isValid() {
        return "valid".equalsIgnoreCase(status);
    }
}
