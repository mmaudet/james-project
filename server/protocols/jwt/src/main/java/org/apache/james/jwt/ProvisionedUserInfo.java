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

import java.time.Instant;
import java.util.Optional;

import org.apache.james.core.Username;

/**
 * Record containing information about an OAuth-provisioned user.
 */
public record ProvisionedUserInfo(
    Username username,
    String oauthSubject,
    Instant provisionedAt,
    String provisionedVia,
    Optional<Instant> lastOAuthLogin
) {

    /**
     * Create a new ProvisionedUserInfo with updated last login time.
     *
     * @param lastLogin The new last login timestamp
     * @return A new instance with updated last login
     */
    public ProvisionedUserInfo withLastLogin(Instant lastLogin) {
        return new ProvisionedUserInfo(
            username,
            oauthSubject,
            provisionedAt,
            provisionedVia,
            Optional.of(lastLogin)
        );
    }
}
