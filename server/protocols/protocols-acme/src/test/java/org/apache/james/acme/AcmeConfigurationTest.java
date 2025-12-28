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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

import org.junit.jupiter.api.Test;

class AcmeConfigurationTest {

    @Test
    void shouldCreateDisabledConfigurationWithDefaults() throws AcmeConfigurationException {
        AcmeConfiguration config = AcmeConfiguration.builder()
            .enabled(false)
            .buildUnchecked();

        assertThat(config.isEnabled()).isFalse();
        assertThat(config.getProviderUri()).isEqualTo("acme://letsencrypt.org");
        assertThat(config.getDaysBeforeExpiryToRenew()).isEqualTo(30);
        assertThat(config.getChallengeHttpPort()).isEqualTo(80);
    }

    @Test
    void shouldCreateEnabledConfigurationWithAllRequiredFields() throws AcmeConfigurationException {
        AcmeConfiguration config = AcmeConfiguration.builder()
            .enabled(true)
            .domain("mail.example.com")
            .email("admin@example.com")
            .tosAccepted(true)
            .build();

        assertThat(config.isEnabled()).isTrue();
        assertThat(config.getDomain()).isEqualTo("mail.example.com");
        assertThat(config.getEmail()).isEqualTo("admin@example.com");
        assertThat(config.isTosAccepted()).isTrue();
    }

    @Test
    void shouldFailWhenEnabledWithoutDomain() {
        assertThatThrownBy(() ->
            AcmeConfiguration.builder()
                .enabled(true)
                .email("admin@example.com")
                .tosAccepted(true)
                .build()
        )
        .isInstanceOf(AcmeConfigurationException.class)
        .hasMessageContaining("acme.domain is required");
    }

    @Test
    void shouldFailWhenEnabledWithoutEmail() {
        assertThatThrownBy(() ->
            AcmeConfiguration.builder()
                .enabled(true)
                .domain("mail.example.com")
                .tosAccepted(true)
                .build()
        )
        .isInstanceOf(AcmeConfigurationException.class)
        .hasMessageContaining("acme.email is required");
    }

    @Test
    void shouldFailWhenEnabledWithoutTosAccepted() {
        assertThatThrownBy(() ->
            AcmeConfiguration.builder()
                .enabled(true)
                .domain("mail.example.com")
                .email("admin@example.com")
                .tosAccepted(false)
                .build()
        )
        .isInstanceOf(AcmeConfigurationException.class)
        .hasMessageContaining("acme.tos.accepted must be true");
    }

    @Test
    void shouldResolveProviderNames() throws AcmeConfigurationException {
        assertThat(AcmeConfiguration.builder()
            .provider("letsencrypt")
            .buildUnchecked()
            .getProviderUri()
        ).isEqualTo("acme://letsencrypt.org");

        assertThat(AcmeConfiguration.builder()
            .provider("letsencrypt-staging")
            .buildUnchecked()
            .getProviderUri()
        ).isEqualTo("acme://letsencrypt.org/staging");

        assertThat(AcmeConfiguration.builder()
            .provider("zerossl")
            .buildUnchecked()
            .getProviderUri()
        ).isEqualTo("https://acme.zerossl.com/v2/DV90");
    }

    @Test
    void shouldUseDirectUrlWhenProviderIsUrl() throws AcmeConfigurationException {
        String customUrl = "https://custom-acme.example.com/directory";
        AcmeConfiguration config = AcmeConfiguration.builder()
            .provider(customUrl)
            .buildUnchecked();

        assertThat(config.getProviderUri()).isEqualTo(customUrl);
    }

    @Test
    void shouldLoadFromProperties() throws AcmeConfigurationException {
        Properties props = new Properties();
        props.setProperty("acme.enabled", "true");
        props.setProperty("acme.domain", "mail.example.com");
        props.setProperty("acme.email", "admin@example.com");
        props.setProperty("acme.tos.accepted", "true");
        props.setProperty("acme.provider", "letsencrypt-staging");
        props.setProperty("acme.renewal.days-before-expiry", "14");
        props.setProperty("acme.domains.additional", "smtp.example.com,imap.example.com");

        AcmeConfiguration config = AcmeConfiguration.from(props);

        assertThat(config.isEnabled()).isTrue();
        assertThat(config.getDomain()).isEqualTo("mail.example.com");
        assertThat(config.getEmail()).isEqualTo("admin@example.com");
        assertThat(config.getProviderUri()).isEqualTo("acme://letsencrypt.org/staging");
        assertThat(config.getDaysBeforeExpiryToRenew()).isEqualTo(14);
        assertThat(config.getAdditionalDomains()).containsExactly("smtp.example.com", "imap.example.com");
    }

    @Test
    void shouldGetAllDomains() throws AcmeConfigurationException {
        AcmeConfiguration config = AcmeConfiguration.builder()
            .enabled(true)
            .domain("mail.example.com")
            .email("admin@example.com")
            .tosAccepted(true)
            .additionalDomains(List.of("smtp.example.com", "imap.example.com"))
            .build();

        assertThat(config.getAllDomains()).containsExactly(
            "mail.example.com", "smtp.example.com", "imap.example.com"
        );
    }

    @Test
    void shouldGetAllDomainsWithOnlyPrimary() throws AcmeConfigurationException {
        AcmeConfiguration config = AcmeConfiguration.builder()
            .enabled(true)
            .domain("mail.example.com")
            .email("admin@example.com")
            .tosAccepted(true)
            .build();

        assertThat(config.getAllDomains()).containsExactly("mail.example.com");
    }

    @Test
    void shouldValidateRenewalDays() {
        assertThatThrownBy(() ->
            AcmeConfiguration.builder()
                .enabled(true)
                .domain("mail.example.com")
                .email("admin@example.com")
                .tosAccepted(true)
                .daysBeforeExpiryToRenew(0)
                .build()
        )
        .isInstanceOf(AcmeConfigurationException.class)
        .hasMessageContaining("must be between 1 and 90");

        assertThatThrownBy(() ->
            AcmeConfiguration.builder()
                .enabled(true)
                .domain("mail.example.com")
                .email("admin@example.com")
                .tosAccepted(true)
                .daysBeforeExpiryToRenew(100)
                .build()
        )
        .isInstanceOf(AcmeConfigurationException.class)
        .hasMessageContaining("must be between 1 and 90");
    }

    @Test
    void shouldValidateChallengePort() {
        assertThatThrownBy(() ->
            AcmeConfiguration.builder()
                .enabled(true)
                .domain("mail.example.com")
                .email("admin@example.com")
                .tosAccepted(true)
                .challengeHttpPort(0)
                .build()
        )
        .isInstanceOf(AcmeConfigurationException.class)
        .hasMessageContaining("must be between 1 and 65535");

        assertThatThrownBy(() ->
            AcmeConfiguration.builder()
                .enabled(true)
                .domain("mail.example.com")
                .email("admin@example.com")
                .tosAccepted(true)
                .challengeHttpPort(70000)
                .build()
        )
        .isInstanceOf(AcmeConfigurationException.class)
        .hasMessageContaining("must be between 1 and 65535");
    }

    @Test
    void shouldSetKeystorePathAndPassword() throws AcmeConfigurationException {
        AcmeConfiguration config = AcmeConfiguration.builder()
            .enabled(true)
            .domain("mail.example.com")
            .email("admin@example.com")
            .tosAccepted(true)
            .keystorePath(Path.of("/custom/path/keystore.p12"))
            .keystorePassword("secret123")
            .build();

        assertThat(config.getKeystorePath()).isEqualTo(Path.of("/custom/path/keystore.p12"));
        assertThat(config.getKeystorePassword()).isEqualTo("secret123");
    }

    @Test
    void shouldHaveProperEqualsAndHashCode() throws AcmeConfigurationException {
        AcmeConfiguration config1 = AcmeConfiguration.builder()
            .enabled(true)
            .domain("mail.example.com")
            .email("admin@example.com")
            .tosAccepted(true)
            .build();

        AcmeConfiguration config2 = AcmeConfiguration.builder()
            .enabled(true)
            .domain("mail.example.com")
            .email("admin@example.com")
            .tosAccepted(true)
            .build();

        assertThat(config1).isEqualTo(config2);
        assertThat(config1.hashCode()).isEqualTo(config2.hashCode());
    }
}
