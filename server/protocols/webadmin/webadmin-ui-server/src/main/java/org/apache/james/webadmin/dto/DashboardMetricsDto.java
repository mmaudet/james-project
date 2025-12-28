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

import java.util.List;
import java.util.Optional;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO for aggregated dashboard metrics.
 */
@JsonInclude(JsonInclude.Include.NON_ABSENT)
public class DashboardMetricsDto {

    private final EmailDto email;
    private final QueueDto queue;
    private final StorageDto storage;
    private final HealthDto health;
    private final Optional<AcmeDto> acme;
    private final Optional<OAuthDto> oauth;

    private DashboardMetricsDto(Builder builder) {
        this.email = builder.email;
        this.queue = builder.queue;
        this.storage = builder.storage;
        this.health = builder.health;
        this.acme = builder.acme;
        this.oauth = builder.oauth;
    }

    public static Builder builder() {
        return new Builder();
    }

    @JsonProperty("email")
    public EmailDto getEmail() {
        return email;
    }

    @JsonProperty("queue")
    public QueueDto getQueue() {
        return queue;
    }

    @JsonProperty("storage")
    public StorageDto getStorage() {
        return storage;
    }

    @JsonProperty("health")
    public HealthDto getHealth() {
        return health;
    }

    @JsonProperty("acme")
    public Optional<AcmeDto> getAcme() {
        return acme;
    }

    @JsonProperty("oauth")
    public Optional<OAuthDto> getOauth() {
        return oauth;
    }

    /**
     * Email statistics DTO.
     */
    public record EmailDto(
        @JsonProperty("sent24h") long sent24h,
        @JsonProperty("received24h") long received24h,
        @JsonProperty("bounced24h") long bounced24h
    ) {}

    /**
     * Queue statistics DTO.
     */
    public record QueueDto(
        @JsonProperty("size") long size,
        @JsonProperty("delayed") long delayed,
        @JsonProperty("processingRate") double processingRate
    ) {}

    /**
     * Storage statistics DTO.
     */
    public record StorageDto(
        @JsonProperty("totalMailboxes") long totalMailboxes,
        @JsonProperty("totalMessages") long totalMessages,
        @JsonProperty("totalSizeBytes") long totalSizeBytes
    ) {}

    /**
     * Health status DTO.
     */
    public record HealthDto(
        @JsonProperty("overall") String overall,
        @JsonProperty("checks") List<HealthCheckDto> checks
    ) {}

    /**
     * Individual health check result DTO.
     */
    @JsonInclude(JsonInclude.Include.NON_ABSENT)
    public record HealthCheckDto(
        @JsonProperty("name") String name,
        @JsonProperty("status") String status,
        @JsonProperty("cause") Optional<String> cause
    ) {}

    /**
     * ACME certificate status DTO.
     */
    @JsonInclude(JsonInclude.Include.NON_ABSENT)
    public record AcmeDto(
        @JsonProperty("enabled") boolean enabled,
        @JsonProperty("domain") Optional<String> domain,
        @JsonProperty("expiresAt") Optional<String> expiresAt,
        @JsonProperty("daysUntilExpiry") Optional<Integer> daysUntilExpiry,
        @JsonProperty("needsRenewal") Optional<Boolean> needsRenewal
    ) {}

    /**
     * OAuth status DTO.
     */
    @JsonInclude(JsonInclude.Include.NON_ABSENT)
    public record OAuthDto(
        @JsonProperty("enabled") boolean enabled,
        @JsonProperty("provisionedUsers") Optional<Integer> provisionedUsers
    ) {}

    /**
     * Builder for DashboardMetricsDto.
     */
    public static class Builder {
        private EmailDto email;
        private QueueDto queue;
        private StorageDto storage;
        private HealthDto health;
        private Optional<AcmeDto> acme = Optional.empty();
        private Optional<OAuthDto> oauth = Optional.empty();

        public Builder email(EmailDto email) {
            this.email = email;
            return this;
        }

        public Builder queue(QueueDto queue) {
            this.queue = queue;
            return this;
        }

        public Builder storage(StorageDto storage) {
            this.storage = storage;
            return this;
        }

        public Builder health(HealthDto health) {
            this.health = health;
            return this;
        }

        public Builder acme(Optional<AcmeDto> acme) {
            this.acme = acme;
            return this;
        }

        public Builder oauth(Optional<OAuthDto> oauth) {
            this.oauth = oauth;
            return this;
        }

        public DashboardMetricsDto build() {
            return new DashboardMetricsDto(this);
        }
    }
}
