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

import java.util.List;
import java.util.Optional;

import org.apache.james.core.Username;

/**
 * Store for tracking OAuth-provisioned users.
 * Records information about users that were automatically created
 * during OAuth authentication.
 */
public interface OAuthProvisionedUserStore {

    /**
     * Record that a user was provisioned via OAuth.
     *
     * @param username The provisioned username
     * @param oauthSubject The OAuth subject claim
     * @param protocol The protocol used (IMAP, SMTP, JMAP)
     */
    void recordProvisioning(Username username, String oauthSubject, String protocol);

    /**
     * Record a login event for an OAuth-provisioned user.
     *
     * @param username The username
     * @param oauthSubject The OAuth subject claim
     * @param protocol The protocol used
     */
    void recordLogin(Username username, String oauthSubject, String protocol);

    /**
     * Get information about a provisioned user.
     *
     * @param username The username to look up
     * @return User info if the user was OAuth-provisioned
     */
    Optional<ProvisionedUserInfo> getInfo(Username username);

    /**
     * Check if a user was provisioned via OAuth.
     *
     * @param username The username to check
     * @return true if the user was OAuth-provisioned
     */
    boolean isOAuthProvisioned(Username username);

    /**
     * List provisioned users with pagination.
     *
     * @param offset Number of users to skip
     * @param limit Maximum number of users to return
     * @return List of provisioned user info
     */
    List<ProvisionedUserInfo> list(int offset, int limit);

    /**
     * Count total number of OAuth-provisioned users.
     *
     * @return Total count
     */
    long count();
}
