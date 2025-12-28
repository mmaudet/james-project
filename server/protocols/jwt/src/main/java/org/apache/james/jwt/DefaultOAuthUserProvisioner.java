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
import java.util.UUID;

import jakarta.inject.Inject;

import org.apache.james.core.Username;
import org.apache.james.user.api.AlreadyExistInUsersRepositoryException;
import org.apache.james.user.api.UsersRepository;
import org.apache.james.user.api.UsersRepositoryException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Default implementation of OAuthUserProvisioner.
 * Creates users in the UsersRepository when they authenticate via OAuth
 * for the first time, if auto-provisioning is enabled.
 */
public class DefaultOAuthUserProvisioner implements OAuthUserProvisioner {

    private static final Logger LOGGER = LoggerFactory.getLogger(DefaultOAuthUserProvisioner.class);

    private final UsersRepository usersRepository;
    private final OAuthProvisioningConfiguration configuration;
    private final OAuthProvisionedUserStore userStore;

    @Inject
    public DefaultOAuthUserProvisioner(
            UsersRepository usersRepository,
            OAuthProvisioningConfiguration configuration,
            OAuthProvisionedUserStore userStore) {
        this.usersRepository = usersRepository;
        this.configuration = configuration;
        this.userStore = userStore;
    }

    @Override
    public Optional<Username> provisionIfNeeded(Username username, String oauthSubject, String protocol) {
        if (!configuration.isEnabled()) {
            LOGGER.debug("OAuth user provisioning is disabled, skipping for {}", username);
            return Optional.of(username);
        }

        if (!isDomainAllowed(username)) {
            LOGGER.warn("OAuth provisioning rejected for {}: domain not in allowed list", username.asString());
            return Optional.empty();
        }

        try {
            if (usersRepository.contains(username)) {
                LOGGER.debug("User {} already exists, recording OAuth login", username.asString());
                userStore.recordLogin(username, oauthSubject, protocol);
                return Optional.of(username);
            }

            if (usersRepository.isReadOnly()) {
                LOGGER.warn("Cannot provision user {}: UsersRepository is read-only", username.asString());
                return Optional.empty();
            }

            String randomPassword = generatePassword();
            usersRepository.addUser(username, randomPassword);
            userStore.recordProvisioning(username, oauthSubject, protocol);

            LOGGER.info("OAuth auto-provisioned user {} via {}", username.asString(), protocol);
            return Optional.of(username);

        } catch (AlreadyExistInUsersRepositoryException e) {
            LOGGER.debug("User {} was created by another thread, treating as existing", username.asString());
            userStore.recordLogin(username, oauthSubject, protocol);
            return Optional.of(username);
        } catch (UsersRepositoryException e) {
            LOGGER.error("Failed to provision OAuth user {}", username.asString(), e);
            return Optional.empty();
        }
    }

    private boolean isDomainAllowed(Username username) {
        if (configuration.getAllowedDomains().isEmpty()) {
            return true;
        }
        return username.getDomainPart()
            .map(domain -> configuration.getAllowedDomains().contains(domain.asString()))
            .orElse(false);
    }

    @Override
    public boolean isProvisioningEnabled() {
        return configuration.isEnabled();
    }

    private String generatePassword() {
        return UUID.randomUUID().toString();
    }
}
