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

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

import jakarta.inject.Inject;

import org.apache.james.webadmin.PublicRoutes;
import org.apache.james.webadmin.dto.LoginRequestDto;
import org.apache.james.webadmin.dto.LoginResponseDto;
import org.apache.james.webadmin.dto.UserInfoDto;
import org.apache.james.webadmin.utils.ErrorResponder;
import org.apache.james.webadmin.utils.JsonExtractor;
import org.apache.james.webadmin.utils.JsonTransformer;
import org.eclipse.jetty.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import spark.Request;
import spark.Response;
import spark.Service;

/**
 * Authentication routes for WebAdmin UI.
 * <p>
 * Provides:
 * <ul>
 *   <li>POST /admin/auth/login - Authenticate and obtain token</li>
 *   <li>POST /admin/auth/logout - Logout (invalidate session)</li>
 *   <li>GET /admin/auth/me - Get current user info</li>
 * </ul>
 * </p>
 * <p>
 * Note: This is a simplified authentication implementation for MVP purposes.
 * In production, this should integrate with James UsersRepository or
 * external identity providers (LDAP, OIDC, etc.).
 * </p>
 */
public class AuthRoutes implements PublicRoutes {
    private static final Logger LOGGER = LoggerFactory.getLogger(AuthRoutes.class);

    public static final String BASE_PATH = "/admin/auth";
    private static final String LOGIN_PATH = BASE_PATH + "/login";
    private static final String LOGOUT_PATH = BASE_PATH + "/logout";
    private static final String ME_PATH = BASE_PATH + "/me";

    private static final String ADMIN_USERNAME = "admin";
    private static final String ADMIN_PASSWORD_ENV = "WEBADMIN_PASSWORD";
    private static final String DEFAULT_ADMIN_PASSWORD = "admin";
    private static final int TOKEN_EXPIRY_HOURS = 24;

    private final JsonTransformer jsonTransformer;
    private final JsonExtractor<LoginRequestDto> loginExtractor;
    private final String adminPassword;

    @Inject
    public AuthRoutes(JsonTransformer jsonTransformer) {
        this.jsonTransformer = jsonTransformer;
        this.loginExtractor = new JsonExtractor<>(LoginRequestDto.class);
        this.adminPassword = resolveAdminPassword();
    }

    private String resolveAdminPassword() {
        String envPassword = System.getenv(ADMIN_PASSWORD_ENV);
        if (envPassword != null && !envPassword.isEmpty()) {
            LOGGER.info("Using admin password from environment variable {}", ADMIN_PASSWORD_ENV);
            return envPassword;
        }
        LOGGER.warn("Using default admin password. Set {} environment variable for production.", ADMIN_PASSWORD_ENV);
        return DEFAULT_ADMIN_PASSWORD;
    }

    @Override
    public String getBasePath() {
        return BASE_PATH;
    }

    @Override
    public void define(Service service) {
        service.post(LOGIN_PATH, this::login, jsonTransformer);
        service.post(LOGOUT_PATH, this::logout, jsonTransformer);
        service.get(ME_PATH, this::getCurrentUser, jsonTransformer);
    }

    private Object login(Request request, Response response) {
        LoginRequestDto loginRequest;
        try {
            loginRequest = loginExtractor.parse(request.body());
        } catch (Exception e) {
            LOGGER.debug("Invalid login request body", e);
            throw ErrorResponder.builder()
                .statusCode(HttpStatus.BAD_REQUEST_400)
                .type(ErrorResponder.ErrorType.INVALID_ARGUMENT)
                .message("Invalid request body")
                .haltError();
        }

        if (loginRequest.username() == null || loginRequest.password() == null) {
            throw ErrorResponder.builder()
                .statusCode(HttpStatus.BAD_REQUEST_400)
                .type(ErrorResponder.ErrorType.INVALID_ARGUMENT)
                .message("Username and password are required")
                .haltError();
        }

        if (ADMIN_USERNAME.equals(loginRequest.username())
            && adminPassword.equals(loginRequest.password())) {

            String token = generateToken(loginRequest.username());
            Instant expiresAt = Instant.now().plus(TOKEN_EXPIRY_HOURS, ChronoUnit.HOURS);

            LOGGER.info("Successful login for user: {}", loginRequest.username());
            return new LoginResponseDto(
                token,
                expiresAt.toString(),
                new UserInfoDto(loginRequest.username(), true)
            );
        }

        LOGGER.warn("Failed login attempt for user: {}", loginRequest.username());
        throw ErrorResponder.builder()
            .statusCode(HttpStatus.UNAUTHORIZED_401)
            .type(ErrorResponder.ErrorType.INVALID_ARGUMENT)
            .message("Invalid credentials")
            .haltError();
    }

    private Object logout(Request request, Response response) {
        response.status(HttpStatus.NO_CONTENT_204);
        return "";
    }

    private Object getCurrentUser(Request request, Response response) {
        Optional<String> authHeader = Optional.ofNullable(request.headers("Authorization"));

        if (authHeader.isEmpty() || !authHeader.get().startsWith("Bearer ")) {
            throw ErrorResponder.builder()
                .statusCode(HttpStatus.UNAUTHORIZED_401)
                .type(ErrorResponder.ErrorType.INVALID_ARGUMENT)
                .message("Authorization header required")
                .haltError();
        }

        String token = authHeader.get().substring("Bearer ".length());
        Optional<String> username = extractUsernameFromToken(token);

        if (username.isEmpty()) {
            throw ErrorResponder.builder()
                .statusCode(HttpStatus.UNAUTHORIZED_401)
                .type(ErrorResponder.ErrorType.INVALID_ARGUMENT)
                .message("Invalid or expired token")
                .haltError();
        }

        return new UserInfoDto(username.get(), true);
    }

    private String generateToken(String username) {
        String payload = username + ":" + Instant.now().plus(TOKEN_EXPIRY_HOURS, ChronoUnit.HOURS).toEpochMilli() + ":" + UUID.randomUUID();
        return Base64.getEncoder().encodeToString(payload.getBytes());
    }

    private Optional<String> extractUsernameFromToken(String token) {
        try {
            String decoded = new String(Base64.getDecoder().decode(token));
            String[] parts = decoded.split(":");
            if (parts.length >= 2) {
                long expiryMillis = Long.parseLong(parts[1]);
                if (Instant.now().toEpochMilli() > expiryMillis) {
                    return Optional.empty();
                }
                return Optional.of(parts[0]);
            }
        } catch (Exception e) {
            LOGGER.debug("Failed to parse token", e);
        }
        return Optional.empty();
    }
}
