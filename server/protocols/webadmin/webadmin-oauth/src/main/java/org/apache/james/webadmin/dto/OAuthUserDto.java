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
package org.apache.james.webadmin.dto;

import java.time.Instant;

import org.apache.james.jwt.ProvisionedUserInfo;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * DTO representing an OAuth-provisioned user.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OAuthUserDto(
    String username,
    Instant provisionedAt,
    String oauthSubject,
    String provisionedVia,
    Instant lastOAuthLogin
) {

    /**
     * Create a DTO from ProvisionedUserInfo.
     *
     * @param info the provisioned user info
     * @return DTO representation
     */
    public static OAuthUserDto from(ProvisionedUserInfo info) {
        return new OAuthUserDto(
            info.username().asString(),
            info.provisionedAt(),
            info.oauthSubject(),
            info.provisionedVia(),
            info.lastOAuthLogin().orElse(null)
        );
    }
}
