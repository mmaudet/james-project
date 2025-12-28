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
package org.apache.james.webadmin.dto;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.apache.james.acme.CertificateInfo;

/**
 * DTO representing certificate information for the REST API.
 */
public record CertificateInfoDto(
    String domain,
    String issuer,
    String serialNumber,
    Instant notBefore,
    Instant notAfter,
    long daysUntilExpiry,
    boolean needsRenewal,
    List<String> subjectAlternativeNames
) {
    /**
     * Create a DTO from a CertificateInfo record.
     *
     * @param info the certificate info
     * @param renewalThresholdDays days before expiry when renewal is needed
     * @return the DTO representation
     */
    public static CertificateInfoDto from(CertificateInfo info, int renewalThresholdDays) {
        long daysUntilExpiry = ChronoUnit.DAYS.between(Instant.now(), info.notAfter());
        return new CertificateInfoDto(
            info.domain(),
            info.issuer(),
            info.serialNumber(),
            info.notBefore(),
            info.notAfter(),
            daysUntilExpiry,
            info.expiresWithinDays(renewalThresholdDays),
            info.subjectAlternativeNames()
        );
    }

    /**
     * Get the domain.
     */
    public String getDomain() {
        return domain;
    }

    /**
     * Get the issuer.
     */
    public String getIssuer() {
        return issuer;
    }

    /**
     * Get the serial number.
     */
    public String getSerialNumber() {
        return serialNumber;
    }

    /**
     * Get the not before date.
     */
    public Instant getNotBefore() {
        return notBefore;
    }

    /**
     * Get the not after date.
     */
    public Instant getNotAfter() {
        return notAfter;
    }

    /**
     * Get days until expiry.
     */
    public long getDaysUntilExpiry() {
        return daysUntilExpiry;
    }

    /**
     * Check if renewal is needed.
     */
    public boolean getNeedsRenewal() {
        return needsRenewal;
    }

    /**
     * Get subject alternative names.
     */
    public List<String> getSubjectAlternativeNames() {
        return subjectAlternativeNames;
    }
}
