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

import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;

import org.bouncycastle.openssl.jcajce.JcaPEMWriter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.shredzone.acme4j.util.KeyPairUtils;

class AcmeAccountManagerTest {

    @TempDir
    Path tempDir;

    private AcmeConfiguration configuration;
    private AcmeAccountManager accountManager;

    @BeforeEach
    void setUp() throws AcmeConfigurationException {
        Path accountKeyPath = tempDir.resolve("acme-account.pem");

        configuration = AcmeConfiguration.builder()
            .enabled(true)
            .domain("test.example.com")
            .email("test@example.com")
            .tosAccepted(true)
            .accountKeyPath(accountKeyPath)
            .build();

        accountManager = new AcmeAccountManager(configuration);
    }

    @Test
    void shouldReturnEmptyWhenNoKeyExists() {
        assertThat(accountManager.loadAccountKeyPair()).isEmpty();
    }

    @Test
    void shouldSaveAndLoadKeyPair() throws Exception {
        KeyPair keyPair = KeyPairUtils.createKeyPair(2048);

        accountManager.saveAccountKeyPair(keyPair);

        var loadedKeyPair = accountManager.loadAccountKeyPair();
        assertThat(loadedKeyPair).isPresent();
        assertThat(loadedKeyPair.get().getPrivate().getEncoded())
            .isEqualTo(keyPair.getPrivate().getEncoded());
        assertThat(loadedKeyPair.get().getPublic().getEncoded())
            .isEqualTo(keyPair.getPublic().getEncoded());
    }

    @Test
    void shouldCreateParentDirectoriesWhenSaving() throws Exception {
        Path nestedPath = tempDir.resolve("nested/dir/acme-account.pem");
        AcmeConfiguration nestedConfig = AcmeConfiguration.builder()
            .enabled(true)
            .domain("test.example.com")
            .email("test@example.com")
            .tosAccepted(true)
            .accountKeyPath(nestedPath)
            .build();

        AcmeAccountManager nestedManager = new AcmeAccountManager(nestedConfig);
        KeyPair keyPair = KeyPairUtils.createKeyPair(2048);

        nestedManager.saveAccountKeyPair(keyPair);

        assertThat(Files.exists(nestedPath)).isTrue();
        assertThat(nestedManager.loadAccountKeyPair()).isPresent();
    }

    @Test
    void shouldReturnEmptyForCorruptedKeyFile() throws Exception {
        Path accountKeyPath = configuration.getAccountKeyPath();
        Files.writeString(accountKeyPath, "not a valid PEM file");

        assertThat(accountManager.loadAccountKeyPair()).isEmpty();
    }

    @Test
    void shouldReadExistingPEMKeyFile() throws Exception {
        // Create a key pair and write it in PEM format
        KeyPair keyPair = KeyPairUtils.createKeyPair(2048);
        Path accountKeyPath = configuration.getAccountKeyPath();

        try (Writer writer = Files.newBufferedWriter(accountKeyPath);
             JcaPEMWriter pemWriter = new JcaPEMWriter(writer)) {
            pemWriter.writeObject(keyPair);
        }

        var loadedKeyPair = accountManager.loadAccountKeyPair();
        assertThat(loadedKeyPair).isPresent();
        assertThat(loadedKeyPair.get().getPrivate().getAlgorithm())
            .isEqualTo(keyPair.getPrivate().getAlgorithm());
    }

    @Test
    void shouldReturnEmptyAccountBeforeInitialization() {
        assertThat(accountManager.getAccount()).isEmpty();
    }

    @Test
    void shouldReturnEmptyLoginBeforeInitialization() {
        assertThat(accountManager.getLogin()).isEmpty();
    }
}
