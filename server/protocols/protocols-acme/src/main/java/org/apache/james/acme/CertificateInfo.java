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

import java.time.Instant;
import java.util.List;

/**
 * Immutable record containing certificate metadata.
 * <p>
 * This record holds information about a certificate obtained via ACME,
 * including validity period, issuer, and subject alternative names.
 * </p>
 *
 * @param domain the primary domain name for this certificate
 * @param notBefore the start of the certificate validity period
 * @param notAfter the end of the certificate validity period
 * @param issuer the certificate issuer distinguished name
 * @param serialNumber the certificate serial number
 * @param subjectAlternativeNames list of all domains covered by this certificate
 */
public record CertificateInfo(
    String domain,
    Instant notBefore,
    Instant notAfter,
    String issuer,
    String serialNumber,
    List<String> subjectAlternativeNames
) {
    private static final long SECONDS_PER_DAY = 86400L;

    /**
     * Creates a new CertificateInfo with defensive copy of SANs list.
     */
    public CertificateInfo {
        subjectAlternativeNames = List.copyOf(subjectAlternativeNames);
    }

    /**
     * Check if the certificate has expired.
     *
     * @return true if the current time is after the certificate's notAfter date
     */
    public boolean isExpired() {
        return Instant.now().isAfter(notAfter);
    }

    /**
     * Check if the certificate expires within the specified number of days.
     * <p>
     * This is useful for determining if a certificate should be renewed.
     * </p>
     *
     * @param days the number of days to check
     * @return true if the certificate expires within the specified days
     */
    public boolean expiresWithinDays(int days) {
        return Instant.now().plusSeconds(days * SECONDS_PER_DAY).isAfter(notAfter);
    }

    /**
     * Check if the certificate is currently valid.
     *
     * @return true if the current time is between notBefore and notAfter
     */
    public boolean isValid() {
        Instant now = Instant.now();
        return now.isAfter(notBefore) && now.isBefore(notAfter);
    }
}
