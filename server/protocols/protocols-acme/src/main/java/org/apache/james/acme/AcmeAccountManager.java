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
package org.apache.james.acme;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.util.Optional;

import jakarta.inject.Inject;

import org.bouncycastle.openssl.PEMKeyPair;
import org.bouncycastle.openssl.PEMParser;
import org.bouncycastle.openssl.jcajce.JcaPEMKeyConverter;
import org.bouncycastle.openssl.jcajce.JcaPEMWriter;
import org.shredzone.acme4j.Account;
import org.shredzone.acme4j.AccountBuilder;
import org.shredzone.acme4j.Login;
import org.shredzone.acme4j.Session;
import org.shredzone.acme4j.exception.AcmeException;
import org.shredzone.acme4j.util.KeyPairUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Manages ACME account registration and key storage.
 * <p>
 * This class handles the lifecycle of ACME accounts, including:
 * <ul>
 *   <li>Creating new accounts with the ACME server</li>
 *   <li>Storing and retrieving account key pairs in PEM format</li>
 *   <li>Reusing existing accounts across server restarts</li>
 * </ul>
 * </p>
 */
public class AcmeAccountManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(AcmeAccountManager.class);
    private static final int KEY_SIZE = 2048;

    private final AcmeConfiguration configuration;
    private Account account;

    /**
     * Creates a new account manager with the specified configuration.
     *
     * @param configuration the ACME configuration
     */
    @Inject
    public AcmeAccountManager(AcmeConfiguration configuration) {
        this.configuration = configuration;
    }

    /**
     * Get or create an ACME account.
     * <p>
     * Creates a new account if none exists, otherwise loads the existing account.
     * The account key pair is persisted in PEM format for reuse across restarts.
     * </p>
     *
     * @return account details including key pair and status
     * @throws org.apache.james.acme.AcmeException if account operations fail
     */
    public AccountInfo getOrCreateAccount() throws org.apache.james.acme.AcmeException {
        try {
            KeyPair keyPair = loadAccountKeyPair().orElseGet(() -> {
                LOGGER.info("No existing account key found, generating new key pair");
                KeyPair newKeyPair = KeyPairUtils.createKeyPair(KEY_SIZE);
                try {
                    saveAccountKeyPair(newKeyPair);
                } catch (org.apache.james.acme.AcmeException e) {
                    throw new RuntimeException("Failed to save account key pair", e);
                }
                return newKeyPair;
            });

            Session session = new Session(configuration.getProviderUri());

            AccountBuilder accountBuilder = new AccountBuilder()
                .addContact("mailto:" + configuration.getEmail())
                .agreeToTermsOfService()
                .useKeyPair(keyPair);

            this.account = accountBuilder.createLogin(session).getAccount();

            LOGGER.info("ACME account ready: {}", account.getLocation());

            return new AccountInfo(
                account.getLocation(),
                keyPair,
                account.getStatus().name()
            );
        } catch (AcmeException e) {
            throw new org.apache.james.acme.AcmeException("Failed to create or retrieve ACME account", e);
        }
    }

    /**
     * Get the current account, if initialized.
     *
     * @return the account, or empty if not yet initialized
     */
    public Optional<Account> getAccount() {
        return Optional.ofNullable(account);
    }

    /**
     * Get a login for the current account.
     *
     * @return the login, or empty if not yet initialized
     */
    public Optional<Login> getLogin() {
        if (account == null) {
            return Optional.empty();
        }
        try {
            KeyPair keyPair = loadAccountKeyPair().orElse(null);
            if (keyPair == null) {
                return Optional.empty();
            }
            Session session = new Session(configuration.getProviderUri());
            return Optional.of(session.login(account.getLocation(), keyPair));
        } catch (Exception e) {
            LOGGER.error("Failed to create login", e);
            return Optional.empty();
        }
    }

    /**
     * Load existing account key pair from storage.
     *
     * @return key pair if previously stored
     */
    public Optional<KeyPair> loadAccountKeyPair() {
        Path keyPath = configuration.getAccountKeyPath();

        if (!Files.exists(keyPath)) {
            LOGGER.debug("Account key file does not exist: {}", keyPath);
            return Optional.empty();
        }

        try (Reader reader = Files.newBufferedReader(keyPath);
             PEMParser pemParser = new PEMParser(reader)) {

            Object object = pemParser.readObject();
            if (object == null) {
                LOGGER.warn("Empty or invalid PEM content in account key file: {}", keyPath);
                return Optional.empty();
            } else if (object instanceof PEMKeyPair pemKeyPair) {
                JcaPEMKeyConverter converter = new JcaPEMKeyConverter();
                KeyPair keyPair = converter.getKeyPair(pemKeyPair);
                LOGGER.info("Loaded existing account key from {}", keyPath);
                return Optional.of(keyPair);
            } else {
                LOGGER.warn("Unexpected content in account key file: {}", object.getClass());
                return Optional.empty();
            }
        } catch (IOException e) {
            LOGGER.error("Failed to load account key from {}", keyPath, e);
            return Optional.empty();
        }
    }

    /**
     * Save account key pair to storage in PEM format.
     *
     * @param keyPair key pair to persist
     * @throws org.apache.james.acme.AcmeException if save fails
     */
    public void saveAccountKeyPair(KeyPair keyPair) throws org.apache.james.acme.AcmeException {
        Path keyPath = configuration.getAccountKeyPath();

        try {
            // Create parent directories if needed
            Path parentDir = keyPath.getParent();
            if (parentDir != null && !Files.exists(parentDir)) {
                Files.createDirectories(parentDir);
            }

            try (Writer writer = Files.newBufferedWriter(keyPath);
                 JcaPEMWriter pemWriter = new JcaPEMWriter(writer)) {
                pemWriter.writeObject(keyPair);
            }

            LOGGER.info("Saved account key to {}", keyPath);
        } catch (IOException e) {
            throw new org.apache.james.acme.AcmeException("Failed to save account key to " + keyPath, e);
        }
    }
}
