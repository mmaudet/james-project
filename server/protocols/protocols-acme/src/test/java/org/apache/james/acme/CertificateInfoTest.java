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

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.junit.jupiter.api.Test;

class CertificateInfoTest {

    @Test
    void shouldIdentifyExpiredCertificate() {
        Instant past = Instant.now().minus(1, ChronoUnit.DAYS);
        CertificateInfo info = new CertificateInfo(
            "example.com",
            past.minus(90, ChronoUnit.DAYS),
            past,
            "CN=Test CA",
            "abc123",
            List.of("example.com")
        );

        assertThat(info.isExpired()).isTrue();
        assertThat(info.isValid()).isFalse();
    }

    @Test
    void shouldIdentifyValidCertificate() {
        Instant now = Instant.now();
        CertificateInfo info = new CertificateInfo(
            "example.com",
            now.minus(30, ChronoUnit.DAYS),
            now.plus(60, ChronoUnit.DAYS),
            "CN=Test CA",
            "abc123",
            List.of("example.com")
        );

        assertThat(info.isExpired()).isFalse();
        assertThat(info.isValid()).isTrue();
    }

    @Test
    void shouldIdentifyCertificateNotYetValid() {
        Instant future = Instant.now().plus(1, ChronoUnit.DAYS);
        CertificateInfo info = new CertificateInfo(
            "example.com",
            future,
            future.plus(90, ChronoUnit.DAYS),
            "CN=Test CA",
            "abc123",
            List.of("example.com")
        );

        assertThat(info.isValid()).isFalse();
        assertThat(info.isExpired()).isFalse();
    }

    @Test
    void shouldDetectExpiryWithinDays() {
        Instant now = Instant.now();
        CertificateInfo info = new CertificateInfo(
            "example.com",
            now.minus(60, ChronoUnit.DAYS),
            now.plus(15, ChronoUnit.DAYS),
            "CN=Test CA",
            "abc123",
            List.of("example.com")
        );

        assertThat(info.expiresWithinDays(30)).isTrue();
        assertThat(info.expiresWithinDays(10)).isFalse();
    }

    @Test
    void shouldContainAllSANs() {
        CertificateInfo info = new CertificateInfo(
            "mail.example.com",
            Instant.now(),
            Instant.now().plus(90, ChronoUnit.DAYS),
            "CN=Test CA",
            "abc123",
            List.of("mail.example.com", "smtp.example.com", "imap.example.com")
        );

        assertThat(info.subjectAlternativeNames()).containsExactly(
            "mail.example.com", "smtp.example.com", "imap.example.com"
        );
    }

    @Test
    void shouldHaveImmutableSANsList() {
        List<String> sans = new java.util.ArrayList<>();
        sans.add("example.com");

        CertificateInfo info = new CertificateInfo(
            "example.com",
            Instant.now(),
            Instant.now().plus(90, ChronoUnit.DAYS),
            "CN=Test CA",
            "abc123",
            sans
        );

        // Original list modification should not affect the record
        sans.add("other.com");

        assertThat(info.subjectAlternativeNames()).containsExactly("example.com");
    }

    @Test
    void shouldProvideAllCertificateMetadata() {
        Instant notBefore = Instant.parse("2024-01-01T00:00:00Z");
        Instant notAfter = Instant.parse("2024-04-01T00:00:00Z");

        CertificateInfo info = new CertificateInfo(
            "mail.example.com",
            notBefore,
            notAfter,
            "CN=Let's Encrypt Authority X3",
            "03abcdef1234",
            List.of("mail.example.com")
        );

        assertThat(info.domain()).isEqualTo("mail.example.com");
        assertThat(info.notBefore()).isEqualTo(notBefore);
        assertThat(info.notAfter()).isEqualTo(notAfter);
        assertThat(info.issuer()).isEqualTo("CN=Let's Encrypt Authority X3");
        assertThat(info.serialNumber()).isEqualTo("03abcdef1234");
    }
}
