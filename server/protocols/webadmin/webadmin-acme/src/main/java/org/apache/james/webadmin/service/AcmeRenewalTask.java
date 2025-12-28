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
package org.apache.james.webadmin.service;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import org.apache.james.acme.AcmeCertificateManager;
import org.apache.james.acme.AcmeConfiguration;
import org.apache.james.acme.CertificateInfo;
import org.apache.james.acme.TlsReloadListener;
import org.apache.james.task.Task;
import org.apache.james.task.TaskExecutionDetails;
import org.apache.james.task.TaskType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Task for performing asynchronous certificate renewal via WebAdmin.
 */
public class AcmeRenewalTask implements Task {
    private static final Logger LOGGER = LoggerFactory.getLogger(AcmeRenewalTask.class);

    public static final TaskType TYPE = TaskType.of("AcmeRenewalTask");

    /**
     * Additional information about the renewal task execution.
     */
    public static class AdditionalInformation implements TaskExecutionDetails.AdditionalInformation {
        private final Instant timestamp;
        private final String domain;
        private final String status;
        private final Optional<Instant> newExpiryDate;

        public AdditionalInformation(Instant timestamp, String domain, String status, Optional<Instant> newExpiryDate) {
            this.timestamp = timestamp;
            this.domain = domain;
            this.status = status;
            this.newExpiryDate = newExpiryDate;
        }

        @Override
        public Instant timestamp() {
            return timestamp;
        }

        public String getDomain() {
            return domain;
        }

        public String getStatus() {
            return status;
        }

        public Optional<Instant> getNewExpiryDate() {
            return newExpiryDate;
        }
    }

    private final AcmeCertificateManager certificateManager;
    private final AcmeConfiguration configuration;
    private final Set<TlsReloadListener> tlsReloadListeners;
    private String status = "pending";
    private Optional<Instant> newExpiryDate = Optional.empty();

    public AcmeRenewalTask(
            AcmeCertificateManager certificateManager,
            AcmeConfiguration configuration,
            Set<TlsReloadListener> tlsReloadListeners) {
        this.certificateManager = certificateManager;
        this.configuration = configuration;
        this.tlsReloadListeners = tlsReloadListeners;
    }

    @Override
    public Result run() {
        status = "in_progress";
        LOGGER.info("Starting certificate renewal task for domain: {}", configuration.getDomain());

        try {
            CertificateInfo cert = certificateManager.requestCertificate().join();
            newExpiryDate = Optional.of(cert.notAfter());
            notifyTlsReload();
            status = "completed";
            LOGGER.info("Certificate renewal task completed successfully");
            return Result.COMPLETED;
        } catch (Exception e) {
            status = "failed";
            LOGGER.error("Certificate renewal task failed", e);
            return Result.PARTIAL;
        }
    }

    @Override
    public TaskType type() {
        return TYPE;
    }

    @Override
    public Optional<TaskExecutionDetails.AdditionalInformation> details() {
        return Optional.of(new AdditionalInformation(
            Clock.systemUTC().instant(),
            configuration.getDomain(),
            status,
            newExpiryDate
        ));
    }

    public String getDomain() {
        return configuration.getDomain();
    }

    private void notifyTlsReload() {
        if (tlsReloadListeners.isEmpty()) {
            LOGGER.debug("No TLS reload listeners registered");
            return;
        }

        LOGGER.info("Notifying {} TLS reload listeners", tlsReloadListeners.size());
        for (TlsReloadListener listener : tlsReloadListeners) {
            try {
                listener.onTlsConfigurationChanged(
                    configuration.getKeystorePath(),
                    configuration.getKeystorePassword()
                );
            } catch (Exception e) {
                LOGGER.error("Error notifying TLS reload listener: {}", listener.getClass().getName(), e);
            }
        }
    }
}
