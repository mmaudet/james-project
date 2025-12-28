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

import java.io.Closeable;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import jakarta.inject.Inject;

import org.apache.james.lifecycle.api.Startable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Scheduler for automatic ACME certificate renewal.
 * <p>
 * This class periodically checks if the current certificate needs renewal
 * and triggers the renewal process automatically when required.
 * </p>
 * <p>
 * After a successful renewal, all registered {@link TlsReloadListener} instances
 * are notified so they can reload their SSL context with the new certificate.
 * </p>
 */
public class AcmeRenewalScheduler implements Startable, Closeable {
    private static final Logger LOGGER = LoggerFactory.getLogger(AcmeRenewalScheduler.class);

    private static final int DEFAULT_CHECK_INTERVAL_HOURS = 24;
    private static final int INITIAL_DELAY_MINUTES = 1;

    private final AcmeConfiguration configuration;
    private final AcmeCertificateManager certificateManager;
    private final Set<TlsReloadListener> tlsReloadListeners;
    private final AcmeActivityLog activityLog;
    private final ScheduledExecutorService scheduler;
    private final AtomicBoolean running;
    private final AtomicReference<Instant> lastRenewalCheck;
    private final AtomicReference<Instant> nextRenewalCheck;

    private ScheduledFuture<?> scheduledTask;

    /**
     * Creates a new renewal scheduler.
     *
     * @param configuration the ACME configuration
     * @param certificateManager the certificate manager for renewal operations
     * @param tlsReloadListeners listeners to notify after renewal
     * @param activityLog the activity log for recording events
     */
    @Inject
    public AcmeRenewalScheduler(
            AcmeConfiguration configuration,
            AcmeCertificateManager certificateManager,
            Set<TlsReloadListener> tlsReloadListeners,
            AcmeActivityLog activityLog) {
        this.configuration = configuration;
        this.certificateManager = certificateManager;
        this.tlsReloadListeners = tlsReloadListeners;
        this.activityLog = activityLog;
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "acme-renewal-scheduler");
            t.setDaemon(true);
            return t;
        });
        this.running = new AtomicBoolean(false);
        this.lastRenewalCheck = new AtomicReference<>();
        this.nextRenewalCheck = new AtomicReference<>();
    }

    /**
     * Start the renewal scheduler.
     * <p>
     * If ACME is disabled in the configuration, this method does nothing.
     * </p>
     */
    public void start() {
        if (!configuration.isEnabled()) {
            LOGGER.info("ACME is disabled, renewal scheduler will not start");
            activityLog.info("ACME renewal scheduler not started (ACME disabled)");
            return;
        }

        if (running.get()) {
            LOGGER.warn("ACME renewal scheduler is already running");
            return;
        }

        int checkIntervalHours = DEFAULT_CHECK_INTERVAL_HOURS;

        LOGGER.info("Starting ACME renewal scheduler with check interval of {} hours", checkIntervalHours);
        activityLog.info("ACME renewal scheduler started with " + checkIntervalHours + " hour check interval");

        scheduledTask = scheduler.scheduleAtFixedRate(
            this::checkAndRenewIfNeeded,
            INITIAL_DELAY_MINUTES,
            checkIntervalHours * 60L,
            TimeUnit.MINUTES
        );

        running.set(true);
        updateNextCheckTime(checkIntervalHours);
    }

    /**
     * Stop the renewal scheduler.
     */
    public void stop() {
        if (!running.get()) {
            return;
        }

        LOGGER.info("Stopping ACME renewal scheduler");
        activityLog.info("ACME renewal scheduler stopped");

        if (scheduledTask != null) {
            scheduledTask.cancel(false);
            scheduledTask = null;
        }

        running.set(false);
    }

    @Override
    public void close() {
        stop();
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            scheduler.shutdownNow();
        }
    }

    /**
     * Check if a renewal is needed and perform it if necessary.
     * <p>
     * This method is called periodically by the scheduler and can also be
     * invoked manually for immediate renewal check.
     * </p>
     */
    public void checkAndRenewIfNeeded() {
        lastRenewalCheck.set(Instant.now());
        updateNextCheckTime(DEFAULT_CHECK_INTERVAL_HOURS);

        try {
            Optional<CertificateInfo> currentCert = certificateManager.getCurrentCertificate();

            if (currentCert.isPresent()) {
                CertificateInfo cert = currentCert.get();
                long daysRemaining = ChronoUnit.DAYS.between(Instant.now(), cert.notAfter());
                LOGGER.debug("Certificate check: {} days remaining until expiry", daysRemaining);
                activityLog.info("Certificate renewal check: " + daysRemaining + " days remaining");
            }

            if (certificateManager.needsRenewal()) {
                LOGGER.info("Certificate needs renewal, initiating renewal process");
                activityLog.info("Certificate needs renewal, starting renewal process");

                try {
                    CertificateInfo newCert = certificateManager.requestCertificate().join();
                    notifyTlsReload();

                    long newDaysRemaining = ChronoUnit.DAYS.between(Instant.now(), newCert.notAfter());
                    LOGGER.info("Certificate renewed successfully, new expiry in {} days", newDaysRemaining);
                    activityLog.info("Certificate renewed successfully, expires in " + newDaysRemaining + " days");
                } catch (Exception e) {
                    LOGGER.error("Certificate renewal failed", e);
                    activityLog.error("Certificate renewal failed: " + e.getMessage());
                }
            } else {
                LOGGER.debug("Certificate does not need renewal");
            }
        } catch (Exception e) {
            LOGGER.error("Error during certificate renewal check", e);
            activityLog.error("Certificate renewal check failed: " + e.getMessage());
        }
    }

    /**
     * Trigger an immediate certificate renewal.
     *
     * @return the new certificate info on success
     * @throws AcmeException if renewal fails
     */
    public CertificateInfo forceRenewal() throws AcmeException {
        LOGGER.info("Forcing certificate renewal");
        activityLog.info("Manual certificate renewal initiated");

        try {
            CertificateInfo newCert = certificateManager.requestCertificate().join();
            notifyTlsReload();

            long daysRemaining = ChronoUnit.DAYS.between(Instant.now(), newCert.notAfter());
            LOGGER.info("Certificate renewed successfully, new expiry in {} days", daysRemaining);
            activityLog.info("Manual renewal completed, certificate expires in " + daysRemaining + " days");

            return newCert;
        } catch (Exception e) {
            activityLog.error("Manual certificate renewal failed: " + e.getMessage());
            throw new AcmeException("Certificate renewal failed", e);
        }
    }

    /**
     * Check if the scheduler is currently running.
     *
     * @return true if the scheduler is running
     */
    public boolean isRunning() {
        return running.get();
    }

    /**
     * Get the timestamp of the last renewal check.
     *
     * @return the last check time, or empty if no check has occurred
     */
    public Optional<Instant> getLastRenewalCheck() {
        return Optional.ofNullable(lastRenewalCheck.get());
    }

    /**
     * Get the timestamp of the next scheduled renewal check.
     *
     * @return the next check time, or empty if scheduler is not running
     */
    public Optional<Instant> getNextRenewalCheck() {
        return Optional.ofNullable(nextRenewalCheck.get());
    }

    private void notifyTlsReload() {
        if (tlsReloadListeners.isEmpty()) {
            LOGGER.debug("No TLS reload listeners registered");
            return;
        }

        LOGGER.info("Notifying {} TLS reload listeners", tlsReloadListeners.size());
        activityLog.info("Notifying " + tlsReloadListeners.size() + " TLS reload listeners");

        for (TlsReloadListener listener : tlsReloadListeners) {
            try {
                listener.onTlsConfigurationChanged(
                    configuration.getKeystorePath(),
                    configuration.getKeystorePassword()
                );
            } catch (Exception e) {
                LOGGER.error("Error notifying TLS reload listener: {}", listener.getClass().getName(), e);
                activityLog.warn("TLS reload listener notification failed: " + listener.getClass().getSimpleName());
            }
        }
    }

    private void updateNextCheckTime(int intervalHours) {
        nextRenewalCheck.set(Instant.now().plus(intervalHours, ChronoUnit.HOURS));
    }
}
