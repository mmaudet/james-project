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

import java.util.Optional;

import jakarta.inject.Inject;

import org.apache.james.core.healthcheck.ComponentName;
import org.apache.james.core.healthcheck.HealthCheck;
import org.apache.james.core.healthcheck.Result;

import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * Health check for ACME certificate expiry status.
 * <p>
 * This health check monitors the certificate validity and reports:
 * <ul>
 *   <li>HEALTHY - certificate is valid with more than 14 days until expiry</li>
 *   <li>DEGRADED - certificate expires within 14 days</li>
 *   <li>UNHEALTHY - certificate expires within 7 days, is expired, or missing</li>
 * </ul>
 * </p>
 */
public class AcmeCertificateExpiryHealthCheck implements HealthCheck {

    private static final ComponentName COMPONENT_NAME = new ComponentName("AcmeCertificateExpiry");
    private static final int WARNING_THRESHOLD_DAYS = 14;
    private static final int CRITICAL_THRESHOLD_DAYS = 7;

    private final AcmeCertificateManager certificateManager;
    private final AcmeConfiguration configuration;

    /**
     * Creates a new certificate expiry health check.
     *
     * @param certificateManager the certificate manager to check
     * @param configuration the ACME configuration
     */
    @Inject
    public AcmeCertificateExpiryHealthCheck(
            AcmeCertificateManager certificateManager,
            AcmeConfiguration configuration) {
        this.certificateManager = certificateManager;
        this.configuration = configuration;
    }

    @Override
    public ComponentName componentName() {
        return COMPONENT_NAME;
    }

    @Override
    public Mono<Result> check() {
        if (!configuration.isEnabled()) {
            return Mono.just(Result.healthy(COMPONENT_NAME));
        }

        return Mono.fromCallable(this::performCheck)
            .subscribeOn(Schedulers.boundedElastic());
    }

    private Result performCheck() {
        Optional<CertificateInfo> certOpt = certificateManager.getCurrentCertificate();

        if (certOpt.isEmpty()) {
            return Result.unhealthy(COMPONENT_NAME, "No ACME certificate found");
        }

        CertificateInfo cert = certOpt.get();

        if (cert.isExpired()) {
            return Result.unhealthy(COMPONENT_NAME,
                "ACME certificate has expired for domain: " + cert.domain());
        }

        if (cert.expiresWithinDays(CRITICAL_THRESHOLD_DAYS)) {
            return Result.unhealthy(COMPONENT_NAME,
                "ACME certificate expires in less than " + CRITICAL_THRESHOLD_DAYS +
                " days for domain: " + cert.domain());
        }

        if (cert.expiresWithinDays(WARNING_THRESHOLD_DAYS)) {
            return Result.degraded(COMPONENT_NAME,
                "ACME certificate expires in less than " + WARNING_THRESHOLD_DAYS +
                " days for domain: " + cert.domain());
        }

        return Result.healthy(COMPONENT_NAME);
    }
}
