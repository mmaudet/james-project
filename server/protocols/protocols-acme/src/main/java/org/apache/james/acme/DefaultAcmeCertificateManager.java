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

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

import jakarta.inject.Inject;

import org.shredzone.acme4j.Authorization;
import org.shredzone.acme4j.Certificate;
import org.shredzone.acme4j.Order;
import org.shredzone.acme4j.Status;
import org.shredzone.acme4j.challenge.Http01Challenge;
import org.shredzone.acme4j.util.KeyPairUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Default implementation of the ACME certificate manager.
 * <p>
 * This implementation uses acme4j to interact with ACME servers
 * and handles the complete certificate lifecycle including:
 * <ul>
 *   <li>Account creation and management</li>
 *   <li>HTTP-01 challenge responses</li>
 *   <li>Certificate ordering and download</li>
 *   <li>PKCS12 keystore management</li>
 * </ul>
 * </p>
 */
public class DefaultAcmeCertificateManager implements AcmeCertificateManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(DefaultAcmeCertificateManager.class);

    private static final int DOMAIN_KEY_SIZE = 2048;
    private static final int MAX_POLL_ATTEMPTS = 10;
    private static final Duration POLL_INTERVAL = Duration.ofSeconds(3);
    private static final String KEY_ALIAS = "acme";

    private final AcmeConfiguration configuration;
    private final AcmeAccountManager accountManager;
    private final Http01ChallengeHandler challengeHandler;
    private final AtomicBoolean initialized = new AtomicBoolean(false);

    private KeyPair domainKeyPair;
    private CertificateInfo currentCertificate;

    /**
     * Creates a new certificate manager with the specified dependencies.
     *
     * @param configuration the ACME configuration
     * @param accountManager the account manager for ACME account operations
     * @param challengeHandler the HTTP-01 challenge handler
     */
    @Inject
    public DefaultAcmeCertificateManager(
            AcmeConfiguration configuration,
            AcmeAccountManager accountManager,
            Http01ChallengeHandler challengeHandler) {
        this.configuration = configuration;
        this.accountManager = accountManager;
        this.challengeHandler = challengeHandler;
    }

    @Override
    public void initialize() throws AcmeException {
        if (!configuration.isEnabled()) {
            LOGGER.info("ACME is disabled, skipping initialization");
            return;
        }

        if (initialized.get()) {
            LOGGER.warn("ACME certificate manager already initialized");
            return;
        }

        LOGGER.info("Initializing ACME certificate manager for domain: {}", configuration.getDomain());

        try {
            // Initialize account
            AccountInfo accountInfo = accountManager.getOrCreateAccount();
            LOGGER.info("ACME account ready: status={}", accountInfo.status());

            // Start challenge handler
            challengeHandler.start();

            // Load existing certificate if available
            loadExistingCertificate();

            initialized.set(true);
            LOGGER.info("ACME certificate manager initialized successfully");
        } catch (Exception e) {
            throw new AcmeException("Failed to initialize ACME certificate manager", e);
        }
    }

    @Override
    public CompletableFuture<CertificateInfo> requestCertificate() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return doRequestCertificate();
            } catch (Exception e) {
                throw new RuntimeException(new AcmeCertificateException("Failed to request certificate", e));
            }
        });
    }

    private CertificateInfo doRequestCertificate() throws AcmeException, AcmeCertificateException {
        LOGGER.info("Requesting certificate for domain: {}", configuration.getDomain());

        // Get the account
        var account = accountManager.getAccount()
            .orElseThrow(() -> new AcmeException("ACME account not initialized"));

        try {
            // Generate or load domain key pair
            domainKeyPair = KeyPairUtils.createKeyPair(DOMAIN_KEY_SIZE);

            // Create order for all domains
            List<String> domains = configuration.getAllDomains();
            LOGGER.info("Requesting certificate for domains: {}", domains);

            Order order = account.newOrder()
                .domains(domains)
                .create();

            LOGGER.info("Order created: {}", order.getLocation());

            // Handle authorizations
            for (Authorization auth : order.getAuthorizations()) {
                if (auth.getStatus() == Status.VALID) {
                    LOGGER.info("Authorization already valid for: {}", auth.getIdentifier().getDomain());
                    continue;
                }

                processAuthorization(auth);
            }

            // Finalize order
            order.execute(domainKeyPair);

            // Wait for order to be ready
            waitForOrderReady(order);

            // Download certificate
            Certificate certificate = order.getCertificate();
            if (certificate == null) {
                throw new AcmeCertificateException("No certificate received from ACME server");
            }

            LOGGER.info("Certificate obtained: {}", certificate.getLocation());

            // Store certificate in keystore
            List<X509Certificate> certChain = certificate.getCertificateChain();
            storeCertificate(certChain);

            // Create certificate info
            X509Certificate leaf = certChain.get(0);
            currentCertificate = createCertificateInfo(leaf);

            LOGGER.info("Certificate successfully stored: expires {}", currentCertificate.notAfter());

            return currentCertificate;
        } catch (org.shredzone.acme4j.exception.AcmeException e) {
            throw new AcmeCertificateException("ACME protocol error during certificate request", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AcmeCertificateException("Certificate request interrupted", e);
        }
    }

    private void processAuthorization(Authorization auth) throws AcmeChallengeException {
        String domain = auth.getIdentifier().getDomain();
        LOGGER.info("Processing authorization for: {}", domain);

        Http01Challenge challenge = auth.findChallenge(Http01Challenge.class)
            .orElseThrow(() -> new AcmeChallengeException(
                "No HTTP-01 challenge available for domain: " + domain));

        // Register challenge
        String token = challenge.getToken();
        String authorization = challenge.getAuthorization();
        challengeHandler.registerChallenge(token, authorization);

        try {
            // Trigger the challenge
            challenge.trigger();
            LOGGER.info("Challenge triggered for domain: {}", domain);

            // Wait for challenge to be validated
            int attempts = 0;
            while (challenge.getStatus() != Status.VALID && attempts < MAX_POLL_ATTEMPTS) {
                if (challenge.getStatus() == Status.INVALID) {
                    throw new AcmeChallengeException("Challenge failed for domain: " + domain +
                        ", error: " + challenge.getError());
                }

                Thread.sleep(POLL_INTERVAL.toMillis());
                challenge.update();
                attempts++;
                LOGGER.debug("Challenge status: {} (attempt {})", challenge.getStatus(), attempts);
            }

            if (challenge.getStatus() != Status.VALID) {
                throw new AcmeChallengeException("Challenge timed out for domain: " + domain);
            }

            LOGGER.info("Challenge validated for domain: {}", domain);
        } catch (org.shredzone.acme4j.exception.AcmeException e) {
            throw new AcmeChallengeException("Challenge error for domain: " + domain, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AcmeChallengeException("Challenge interrupted for domain: " + domain, e);
        } finally {
            challengeHandler.removeChallenge(token);
        }
    }

    private void waitForOrderReady(Order order) throws AcmeCertificateException, InterruptedException {
        int attempts = 0;
        while (order.getStatus() != Status.VALID && attempts < MAX_POLL_ATTEMPTS) {
            if (order.getStatus() == Status.INVALID) {
                throw new AcmeCertificateException("Order failed: " + order.getError());
            }

            Thread.sleep(POLL_INTERVAL.toMillis());
            try {
                order.update();
            } catch (org.shredzone.acme4j.exception.AcmeException e) {
                throw new AcmeCertificateException("Failed to update order status", e);
            }
            attempts++;
            LOGGER.debug("Order status: {} (attempt {})", order.getStatus(), attempts);
        }

        if (order.getStatus() != Status.VALID) {
            throw new AcmeCertificateException("Order timed out with status: " + order.getStatus());
        }
    }

    private void storeCertificate(List<X509Certificate> certChain) throws AcmeCertificateException {
        Path keystorePath = configuration.getKeystorePath();
        String password = configuration.getKeystorePassword();

        try {
            // Create parent directories if needed
            Path parentDir = keystorePath.getParent();
            if (parentDir != null && !Files.exists(parentDir)) {
                Files.createDirectories(parentDir);
            }

            KeyStore keyStore = KeyStore.getInstance("PKCS12");
            keyStore.load(null, password.toCharArray());

            // Store the private key and certificate chain
            X509Certificate[] chain = certChain.toArray(new X509Certificate[0]);
            keyStore.setKeyEntry(KEY_ALIAS, domainKeyPair.getPrivate(), password.toCharArray(), chain);

            try (FileOutputStream fos = new FileOutputStream(keystorePath.toFile())) {
                keyStore.store(fos, password.toCharArray());
            }

            LOGGER.info("Certificate stored in keystore: {}", keystorePath);
        } catch (KeyStoreException | IOException | NoSuchAlgorithmException | CertificateException e) {
            throw new AcmeCertificateException("Failed to store certificate in keystore", e);
        }
    }

    private void loadExistingCertificate() {
        Path keystorePath = configuration.getKeystorePath();
        String password = configuration.getKeystorePassword();

        if (!Files.exists(keystorePath)) {
            LOGGER.info("No existing keystore found at {}", keystorePath);
            return;
        }

        try {
            KeyStore keyStore = KeyStore.getInstance("PKCS12");
            try (FileInputStream fis = new FileInputStream(keystorePath.toFile())) {
                keyStore.load(fis, password.toCharArray());
            }

            java.security.cert.Certificate cert = keyStore.getCertificate(KEY_ALIAS);
            if (cert instanceof X509Certificate x509Cert) {
                currentCertificate = createCertificateInfo(x509Cert);
                LOGGER.info("Loaded existing certificate: expires {}", currentCertificate.notAfter());
            }
        } catch (Exception e) {
            LOGGER.warn("Failed to load existing certificate: {}", e.getMessage());
        }
    }

    private CertificateInfo createCertificateInfo(X509Certificate cert) {
        List<String> sans = new ArrayList<>();
        try {
            Collection<List<?>> altNames = cert.getSubjectAlternativeNames();
            if (altNames != null) {
                for (List<?> altName : altNames) {
                    if (altName.size() >= 2) {
                        Integer type = (Integer) altName.get(0);
                        // Type 2 is DNS name
                        if (type == 2) {
                            sans.add((String) altName.get(1));
                        }
                    }
                }
            }
        } catch (Exception e) {
            LOGGER.debug("Could not extract SANs from certificate", e);
        }

        return new CertificateInfo(
            configuration.getDomain(),
            cert.getNotBefore().toInstant(),
            cert.getNotAfter().toInstant(),
            cert.getIssuerX500Principal().getName(),
            cert.getSerialNumber().toString(16),
            sans.isEmpty() ? List.of(configuration.getDomain()) : sans
        );
    }

    @Override
    public boolean needsRenewal() {
        if (currentCertificate == null) {
            LOGGER.debug("No certificate exists, renewal needed");
            return true;
        }

        if (currentCertificate.isExpired()) {
            LOGGER.info("Certificate is expired, renewal needed");
            return true;
        }

        if (currentCertificate.expiresWithinDays(configuration.getDaysBeforeExpiryToRenew())) {
            LOGGER.info("Certificate expires within {} days, renewal recommended",
                configuration.getDaysBeforeExpiryToRenew());
            return true;
        }

        return false;
    }

    @Override
    public Optional<CertificateInfo> getCurrentCertificate() {
        return Optional.ofNullable(currentCertificate);
    }

    @Override
    public Optional<String> getChallengeResponse(String token) {
        return challengeHandler.getAuthorization(token);
    }

    @Override
    public void shutdown() {
        LOGGER.info("Shutting down ACME certificate manager");
        challengeHandler.stop();
        initialized.set(false);
    }
}
