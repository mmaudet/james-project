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

import java.util.Optional;

import org.apache.james.jwt.OAuthProvisioningConfiguration;
import org.apache.james.jwt.OidcSASLConfiguration;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * DTO representing the current status of OAuth/OIDC configuration.
 */
@JsonInclude(JsonInclude.Include.NON_ABSENT)
public record OAuthStatusDto(
    boolean enabled,
    Optional<String> issuerUrl,
    Optional<String> jwksUrl,
    Optional<String> claim,
    Optional<String> scope,
    boolean introspectionEnabled,
    boolean userInfoEnabled,
    boolean userProvisioningEnabled,
    long provisionedUserCount
) {

    /**
     * Create a status DTO for when OAuth is disabled.
     *
     * @return status DTO indicating OAuth is disabled
     */
    public static OAuthStatusDto disabled() {
        return new OAuthStatusDto(
            false,
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            false,
            false,
            false,
            0
        );
    }

    /**
     * Create a status DTO from the current OAuth state.
     *
     * @param oidcConfig the OIDC SASL configuration
     * @param provisioningConfig the user provisioning configuration
     * @param provisionedUserCount count of OAuth-provisioned users
     * @return populated status DTO
     */
    public static OAuthStatusDto from(
            OidcSASLConfiguration oidcConfig,
            OAuthProvisioningConfiguration provisioningConfig,
            long provisionedUserCount) {

        return new OAuthStatusDto(
            true,
            Optional.of(oidcConfig.getOidcConfigurationURL().toString()),
            Optional.of(oidcConfig.getJwksURL().toString()),
            Optional.of(oidcConfig.getClaim()),
            Optional.of(oidcConfig.getScope()),
            oidcConfig.getIntrospectionEndpoint().isPresent(),
            oidcConfig.getUserInfoEndpoint().isPresent(),
            provisioningConfig.isEnabled(),
            provisionedUserCount
        );
    }
}
