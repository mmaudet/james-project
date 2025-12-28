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

import java.util.List;
import java.util.stream.Collectors;

import org.apache.james.jwt.ProvisionedUserInfo;

/**
 * DTO representing a paginated list of OAuth-provisioned users.
 */
public record OAuthUsersDto(
    List<OAuthUserDto> users,
    long total,
    int offset,
    int limit
) {

    /**
     * Create a DTO from a list of ProvisionedUserInfo and pagination parameters.
     *
     * @param users list of provisioned user info
     * @param total total count of all provisioned users
     * @param offset pagination offset
     * @param limit pagination limit
     * @return DTO representation
     */
    public static OAuthUsersDto from(List<ProvisionedUserInfo> users, long total, int offset, int limit) {
        List<OAuthUserDto> userDtos = users.stream()
            .map(OAuthUserDto::from)
            .collect(Collectors.toList());

        return new OAuthUsersDto(userDtos, total, offset, limit);
    }
}
