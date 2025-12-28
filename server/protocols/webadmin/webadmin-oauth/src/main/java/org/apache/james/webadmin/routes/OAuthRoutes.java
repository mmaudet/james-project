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
package org.apache.james.webadmin.routes;

import java.util.Optional;

import jakarta.inject.Inject;

import org.apache.james.jwt.OAuthProvisionedUserStore;
import org.apache.james.jwt.OAuthProvisioningConfiguration;
import org.apache.james.jwt.OidcSASLConfiguration;
import org.apache.james.webadmin.Routes;
import org.apache.james.webadmin.dto.OAuthStatusDto;
import org.apache.james.webadmin.dto.OAuthTestResultDto;
import org.apache.james.webadmin.dto.OAuthUsersDto;
import org.apache.james.webadmin.service.OAuthTestService;
import org.apache.james.webadmin.utils.ErrorResponder;
import org.apache.james.webadmin.utils.ErrorResponder.ErrorType;
import org.apache.james.webadmin.utils.JsonTransformer;
import org.eclipse.jetty.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import spark.Request;
import spark.Response;
import spark.Service;

/**
 * WebAdmin routes for OAuth/OIDC management.
 * <p>
 * Provides REST endpoints for:
 * <ul>
 *   <li>GET /oauth/status - Get OAuth configuration status</li>
 *   <li>POST /oauth/test - Test OIDC connectivity</li>
 *   <li>GET /oauth/users - List OAuth-provisioned users</li>
 * </ul>
 * </p>
 */
public class OAuthRoutes implements Routes {

    private static final Logger LOGGER = LoggerFactory.getLogger(OAuthRoutes.class);

    public static final String BASE_PATH = "/oauth";
    private static final String STATUS_PATH = BASE_PATH + "/status";
    private static final String TEST_PATH = BASE_PATH + "/test";
    private static final String USERS_PATH = BASE_PATH + "/users";

    private static final int DEFAULT_LIMIT = 100;
    private static final int MAX_LIMIT = 1000;

    private final Optional<OidcSASLConfiguration> oidcConfig;
    private final OAuthProvisioningConfiguration provisioningConfig;
    private final OAuthProvisionedUserStore userStore;
    private final OAuthTestService testService;
    private final JsonTransformer jsonTransformer;

    @Inject
    public OAuthRoutes(
            Optional<OidcSASLConfiguration> oidcConfig,
            OAuthProvisioningConfiguration provisioningConfig,
            OAuthProvisionedUserStore userStore,
            OAuthTestService testService,
            JsonTransformer jsonTransformer) {
        this.oidcConfig = oidcConfig;
        this.provisioningConfig = provisioningConfig;
        this.userStore = userStore;
        this.testService = testService;
        this.jsonTransformer = jsonTransformer;
    }

    @Override
    public String getBasePath() {
        return BASE_PATH;
    }

    @Override
    public void define(Service service) {
        service.get(STATUS_PATH, this::getStatus, jsonTransformer);
        service.post(TEST_PATH, this::testConnection, jsonTransformer);
        service.get(USERS_PATH, this::listUsers, jsonTransformer);
    }

    private OAuthStatusDto getStatus(Request request, Response response) {
        LOGGER.debug("Getting OAuth status");

        if (oidcConfig.isEmpty()) {
            throw ErrorResponder.builder()
                .statusCode(HttpStatus.NOT_FOUND_404)
                .type(ErrorType.NOT_FOUND)
                .message("OAuth/OIDC is not configured")
                .haltError();
        }

        return OAuthStatusDto.from(oidcConfig.get(), provisioningConfig, userStore.count());
    }

    private OAuthTestResultDto testConnection(Request request, Response response) {
        LOGGER.debug("Testing OIDC connectivity");

        if (oidcConfig.isEmpty()) {
            throw ErrorResponder.builder()
                .statusCode(HttpStatus.BAD_REQUEST_400)
                .type(ErrorType.INVALID_ARGUMENT)
                .message("OAuth/OIDC is not configured")
                .haltError();
        }

        return testService.testOidcConnectivity(oidcConfig.get());
    }

    private OAuthUsersDto listUsers(Request request, Response response) {
        LOGGER.debug("Listing OAuth-provisioned users");

        if (!provisioningConfig.isEnabled()) {
            throw ErrorResponder.builder()
                .statusCode(HttpStatus.BAD_REQUEST_400)
                .type(ErrorType.INVALID_ARGUMENT)
                .message("OAuth user provisioning is not enabled")
                .haltError();
        }

        int offset = parseIntParam(request, "offset", 0);
        int limit = Math.min(parseIntParam(request, "limit", DEFAULT_LIMIT), MAX_LIMIT);

        return OAuthUsersDto.from(userStore.list(offset, limit), userStore.count(), offset, limit);
    }

    private int parseIntParam(Request request, String name, int defaultValue) {
        String value = request.queryParams(name);
        if (value == null || value.isEmpty()) {
            return defaultValue;
        }
        try {
            return Math.max(0, Integer.parseInt(value));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
