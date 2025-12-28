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

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Duration;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

/**
 * Integration test for ACME certificate management using Pebble.
 * <p>
 * Pebble is a small ACME test server from Let's Encrypt.
 * This test verifies the full certificate request flow.
 * </p>
 * <p>
 * Note: This test requires Docker and is marked with @Tag("integration")
 * so it can be excluded from regular unit test runs.
 * </p>
 */
@Tag("integration")
@Testcontainers
class PebbleIntegrationTest {

    private static final String PEBBLE_IMAGE = "letsencrypt/pebble:latest";
    private static final String CHALLTESTSRV_IMAGE = "letsencrypt/pebble-challtestsrv:latest";

    private static final int PEBBLE_PORT = 14000;
    private static final int PEBBLE_MGMT_PORT = 15000;
    private static final int CHALLTESTSRV_HTTP_PORT = 8055;
    private static final int CHALLTESTSRV_MGMT_PORT = 8056;

    @TempDir
    Path tempDir;

    private Network network;

    private GenericContainer<?> challengeServer;

    private GenericContainer<?> pebble;

    private AcmeConfiguration configuration;
    private AcmeAccountManager accountManager;
    private Http01ChallengeHandler challengeHandler;
    private DefaultAcmeCertificateManager certificateManager;

    @BeforeEach
    void setUp() throws Exception {
        network = Network.newNetwork();

        // Start challenge test server first
        challengeServer = new GenericContainer<>(DockerImageName.parse(CHALLTESTSRV_IMAGE))
            .withNetwork(network)
            .withNetworkAliases("challtestsrv")
            .withExposedPorts(CHALLTESTSRV_HTTP_PORT, CHALLTESTSRV_MGMT_PORT)
            .withCommand("-http01", "", "-https01", "", "-tlsalpn01", "")
            .waitingFor(Wait.forHttp("/").forPort(CHALLTESTSRV_MGMT_PORT).forStatusCode(200));

        challengeServer.start();

        // Start Pebble
        pebble = new GenericContainer<>(DockerImageName.parse(PEBBLE_IMAGE))
            .withNetwork(network)
            .withNetworkAliases("pebble")
            .withExposedPorts(PEBBLE_PORT, PEBBLE_MGMT_PORT)
            .withEnv("PEBBLE_VA_NOSLEEP", "1")
            .withEnv("PEBBLE_VA_ALWAYS_VALID", "1")  // For testing purposes
            .withCommand("-config", "/test/config/pebble-config.json", "-strict")
            .waitingFor(Wait.forHttp("/dir")
                .forPort(PEBBLE_PORT)
                .usingTls()
                .allowInsecure()
                .forStatusCode(200)
                .withStartupTimeout(Duration.ofMinutes(2)));

        pebble.start();

        // Configure ACME to use Pebble
        String pebbleUrl = String.format("https://%s:%d/dir",
            pebble.getHost(), pebble.getMappedPort(PEBBLE_PORT));

        configuration = AcmeConfiguration.builder()
            .enabled(true)
            .domain("test.example.com")
            .email("admin@example.com")
            .tosAccepted(true)
            .providerUri(pebbleUrl)
            .keystorePath(tempDir.resolve("keystore.p12"))
            .accountKeyPath(tempDir.resolve("account.pem"))
            .challengeHttpPort(0)  // Will be assigned dynamically
            .build();

        accountManager = new AcmeAccountManager(configuration);
        challengeHandler = new Http01ChallengeHandler(configuration);
        certificateManager = new DefaultAcmeCertificateManager(
            configuration, accountManager, challengeHandler);
    }

    @AfterEach
    void tearDown() {
        if (certificateManager != null) {
            certificateManager.shutdown();
        }
        if (pebble != null) {
            pebble.stop();
        }
        if (challengeServer != null) {
            challengeServer.stop();
        }
        if (network != null) {
            network.close();
        }
    }

    @Test
    void shouldCreateAccountSuccessfully() throws AcmeException {
        AccountInfo accountInfo = accountManager.getOrCreateAccount();

        assertThat(accountInfo).isNotNull();
        assertThat(accountInfo.accountUrl()).isNotNull();
        assertThat(accountInfo.keyPair()).isNotNull();
        assertThat(accountInfo.status()).isNotNull();
    }

    @Test
    void shouldInitializeCertificateManager() throws AcmeException {
        certificateManager.initialize();

        assertThat(certificateManager.getCurrentCertificate()).isEmpty();
        assertThat(certificateManager.needsRenewal()).isTrue();
    }

    @Test
    void shouldRequestCertificate() throws Exception {
        certificateManager.initialize();

        CertificateInfo certInfo = certificateManager.requestCertificate().get();

        assertThat(certInfo).isNotNull();
        assertThat(certInfo.domain()).isEqualTo("test.example.com");
        assertThat(certInfo.isValid()).isTrue();
        assertThat(certInfo.isExpired()).isFalse();
    }

    @Test
    void shouldStoreCertificateInKeystore() throws Exception {
        certificateManager.initialize();
        certificateManager.requestCertificate().get();

        assertThat(configuration.getKeystorePath()).exists();
    }

    @Test
    void shouldNotNeedRenewalAfterObtainingCertificate() throws Exception {
        certificateManager.initialize();
        certificateManager.requestCertificate().get();

        assertThat(certificateManager.needsRenewal()).isFalse();
        assertThat(certificateManager.getCurrentCertificate()).isPresent();
    }

    @Test
    void shouldReuseSavedAccountKey() throws AcmeException {
        // First call creates and saves the account
        AccountInfo account1 = accountManager.getOrCreateAccount();

        // Create a new manager instance
        AcmeAccountManager newManager = new AcmeAccountManager(configuration);
        AccountInfo account2 = newManager.getOrCreateAccount();

        // Should reuse the same key
        assertThat(account2.keyPair().getPublic().getEncoded())
            .isEqualTo(account1.keyPair().getPublic().getEncoded());
    }
}
