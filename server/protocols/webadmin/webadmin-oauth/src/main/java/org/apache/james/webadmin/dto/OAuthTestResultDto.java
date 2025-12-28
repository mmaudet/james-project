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
import java.util.Optional;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * DTO representing the result of an OIDC connectivity test.
 */
@JsonInclude(JsonInclude.Include.NON_ABSENT)
public record OAuthTestResultDto(
    boolean success,
    boolean issuerReachable,
    boolean jwksReachable,
    Optional<Integer> jwksKeyCount,
    Optional<List<String>> supportedAlgorithms,
    Optional<Boolean> introspectionReachable,
    String message,
    Optional<String> error
) {

    /**
     * Create a successful test result.
     *
     * @param issuerReachable whether the issuer discovery endpoint is reachable
     * @param jwksReachable whether the JWKS endpoint is reachable
     * @param keyCount number of keys found in JWKS
     * @param algorithms supported algorithms from JWKS keys
     * @param introspectionReachable whether the introspection endpoint is reachable (if configured)
     * @return success result DTO
     */
    public static OAuthTestResultDto success(
            boolean issuerReachable,
            boolean jwksReachable,
            int keyCount,
            List<String> algorithms,
            Optional<Boolean> introspectionReachable) {
        boolean overallSuccess = issuerReachable && jwksReachable;
        String message = overallSuccess
            ? "OIDC connectivity test passed"
            : "OIDC connectivity issues detected";

        return new OAuthTestResultDto(
            overallSuccess,
            issuerReachable,
            jwksReachable,
            Optional.of(keyCount),
            Optional.of(algorithms),
            introspectionReachable,
            message,
            Optional.empty()
        );
    }

    /**
     * Create a failed test result.
     *
     * @param issuerReachable whether the issuer was reachable
     * @param jwksReachable whether JWKS was reachable
     * @param errorMessage the error message
     * @return failure result DTO
     */
    public static OAuthTestResultDto failure(
            boolean issuerReachable,
            boolean jwksReachable,
            String errorMessage) {
        return new OAuthTestResultDto(
            false,
            issuerReachable,
            jwksReachable,
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            "OIDC connectivity test failed",
            Optional.of(errorMessage)
        );
    }
}
