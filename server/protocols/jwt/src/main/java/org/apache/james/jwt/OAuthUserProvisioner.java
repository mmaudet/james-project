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

package org.apache.james.jwt;

import java.util.Optional;

import org.apache.james.core.Username;

/**
 * Interface for OAuth user provisioning.
 * Provides automatic user creation for OAuth-authenticated users
 * who don't yet have an account in James.
 */
public interface OAuthUserProvisioner {

    /**
     * Provision user if auto-provisioning is enabled and user doesn't exist.
     *
     * @param username The validated username from OAuth token
     * @param oauthSubject The OAuth subject claim (sub)
     * @param protocol The protocol used (IMAP, SMTP, JMAP)
     * @return The username if provisioning succeeded or user already exists,
     *         empty if provisioning failed or is not allowed
     */
    Optional<Username> provisionIfNeeded(Username username, String oauthSubject, String protocol);

    /**
     * Check if auto-provisioning is enabled.
     *
     * @return true if OAuth user provisioning is enabled
     */
    boolean isProvisioningEnabled();
}
