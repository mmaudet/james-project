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

import org.apache.james.acme.AcmeConfiguration;
import org.apache.james.acme.AcmeRenewalScheduler;
import org.apache.james.acme.Http01ChallengeHandler;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * DTO representing the current status of the ACME service.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AcmeStatusDto(
    boolean enabled,
    String domain,
    String provider,
    String providerUri,
    String challengeType,
    Integer challengeHttpPort,
    Boolean challengeServerRunning,
    String status,
    Integer daysBeforeExpiryToRenew,
    Instant lastRenewalCheck,
    Instant nextRenewalCheck
) {
    /**
     * Create a status DTO for when ACME is disabled.
     *
     * @return status DTO indicating ACME is disabled
     */
    public static AcmeStatusDto disabled() {
        return new AcmeStatusDto(false, null, null, null, null, null, null, null, null, null, null);
    }

    /**
     * Create a status DTO from the current ACME state.
     *
     * @param config the ACME configuration
     * @param scheduler the renewal scheduler
     * @param challengeHandler the HTTP-01 challenge handler
     * @return populated status DTO
     */
    public static AcmeStatusDto from(
            AcmeConfiguration config,
            AcmeRenewalScheduler scheduler,
            Http01ChallengeHandler challengeHandler) {
        if (!config.isEnabled()) {
            return disabled();
        }

        String providerName = extractProviderName(config.getProviderUri());

        return new AcmeStatusDto(
            true,
            config.getDomain(),
            providerName,
            config.getProviderUri(),
            "http-01",
            config.getChallengeHttpPort(),
            challengeHandler.isRunning(),
            scheduler.isRunning() ? "active" : "stopped",
            config.getDaysBeforeExpiryToRenew(),
            scheduler.getLastRenewalCheck().orElse(null),
            scheduler.getNextRenewalCheck().orElse(null)
        );
    }

    private static String extractProviderName(String providerUri) {
        if (providerUri == null) {
            return null;
        }
        if (providerUri.contains("letsencrypt.org/staging")) {
            return "letsencrypt-staging";
        }
        if (providerUri.contains("letsencrypt.org")) {
            return "letsencrypt";
        }
        if (providerUri.contains("zerossl.com")) {
            return "zerossl";
        }
        if (providerUri.contains("buypass")) {
            return "buypass";
        }
        return "custom";
    }

    /**
     * Get the enabled status.
     */
    public boolean getEnabled() {
        return enabled;
    }

    /**
     * Get the domain.
     */
    public String getDomain() {
        return domain;
    }

    /**
     * Get the provider name.
     */
    public String getProvider() {
        return provider;
    }

    /**
     * Get the provider URI.
     */
    public String getProviderUri() {
        return providerUri;
    }

    /**
     * Get the challenge type.
     */
    public String getChallengeType() {
        return challengeType;
    }

    /**
     * Get the challenge HTTP port.
     */
    public Integer getChallengeHttpPort() {
        return challengeHttpPort;
    }

    /**
     * Get whether the challenge server is running.
     */
    public Boolean getChallengeServerRunning() {
        return challengeServerRunning;
    }

    /**
     * Get the service status.
     */
    public String getStatus() {
        return status;
    }

    /**
     * Get the days before expiry to renew.
     */
    public Integer getDaysBeforeExpiryToRenew() {
        return daysBeforeExpiryToRenew;
    }

    /**
     * Get the last renewal check timestamp.
     */
    public Instant getLastRenewalCheck() {
        return lastRenewalCheck;
    }

    /**
     * Get the next renewal check timestamp.
     */
    public Instant getNextRenewalCheck() {
        return nextRenewalCheck;
    }
}
