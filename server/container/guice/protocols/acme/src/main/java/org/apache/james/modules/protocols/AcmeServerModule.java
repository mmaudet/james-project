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
package org.apache.james.modules.protocols;

import java.io.FileNotFoundException;
import java.util.Set;

import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.james.acme.AcmeAccountManager;
import org.apache.james.acme.AcmeActivityLog;
import org.apache.james.acme.AcmeCertificateExpiryHealthCheck;
import org.apache.james.acme.AcmeCertificateManager;
import org.apache.james.acme.AcmeConfiguration;
import org.apache.james.acme.AcmeConfigurationException;
import org.apache.james.acme.AcmeRenewalScheduler;
import org.apache.james.acme.DefaultAcmeCertificateManager;
import org.apache.james.acme.Http01ChallengeHandler;
import org.apache.james.acme.TlsReloadListener;
import org.apache.james.core.healthcheck.HealthCheck;
import org.apache.james.lifecycle.api.Startable;
import org.apache.james.utils.InitializationOperation;
import org.apache.james.utils.InitilizationOperationBuilder;
import org.apache.james.utils.PropertiesProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.inject.AbstractModule;
import com.google.inject.Provides;
import com.google.inject.Scopes;
import com.google.inject.Singleton;
import com.google.inject.multibindings.Multibinder;
import com.google.inject.multibindings.ProvidesIntoSet;

/**
 * Guice module for ACME certificate management integration.
 * <p>
 * This module provides:
 * <ul>
 *   <li>ACME configuration loaded from acme.properties</li>
 *   <li>Certificate manager for obtaining and renewing certificates</li>
 *   <li>Automatic renewal scheduler</li>
 *   <li>Health check for certificate expiry monitoring</li>
 * </ul>
 * </p>
 */
public class AcmeServerModule extends AbstractModule {
    private static final Logger LOGGER = LoggerFactory.getLogger(AcmeServerModule.class);

    private static final String ACME_PROPERTIES_FILE = "acme";

    @Override
    protected void configure() {
        bind(AcmeCertificateManager.class).to(DefaultAcmeCertificateManager.class).in(Scopes.SINGLETON);
        bind(Http01ChallengeHandler.class).in(Scopes.SINGLETON);
        bind(AcmeAccountManager.class).in(Scopes.SINGLETON);
        bind(AcmeActivityLog.class).in(Scopes.SINGLETON);
        // AcmeRenewalScheduler is provided by @Provides method below

        Multibinder.newSetBinder(binder(), TlsReloadListener.class);
    }

    @Provides
    @Singleton
    AcmeConfiguration provideConfiguration(PropertiesProvider propertiesProvider) throws ConfigurationException {
        try {
            org.apache.commons.configuration2.Configuration configuration =
                propertiesProvider.getConfiguration(ACME_PROPERTIES_FILE);
            return AcmeConfiguration.from(toProperties(configuration));
        } catch (FileNotFoundException e) {
            LOGGER.info("No acme.properties file found, ACME will be disabled");
            return AcmeConfiguration.builder()
                .enabled(false)
                .buildUnchecked();
        } catch (AcmeConfigurationException e) {
            throw new ConfigurationException("Invalid ACME configuration", e);
        }
    }

    @Provides
    @Singleton
    AcmeRenewalScheduler provideRenewalScheduler(
            AcmeConfiguration configuration,
            AcmeCertificateManager certificateManager,
            Set<TlsReloadListener> tlsReloadListeners,
            AcmeActivityLog activityLog) {
        return new AcmeRenewalScheduler(configuration, certificateManager, tlsReloadListeners, activityLog);
    }

    @ProvidesIntoSet
    InitializationOperation initAcme(
            AcmeCertificateManager certificateManager,
            AcmeRenewalScheduler scheduler) {
        return InitilizationOperationBuilder
            .forClass(AcmeInitializer.class)
            .init(() -> {
                certificateManager.initialize();
                scheduler.start();
            });
    }

    @ProvidesIntoSet
    HealthCheck acmeHealthCheck(
            AcmeCertificateManager certificateManager,
            AcmeConfiguration configuration) {
        return new AcmeCertificateExpiryHealthCheck(certificateManager, configuration);
    }

    private java.util.Properties toProperties(org.apache.commons.configuration2.Configuration configuration) {
        java.util.Properties props = new java.util.Properties();
        configuration.getKeys().forEachRemaining(key ->
            props.setProperty(key, configuration.getString(key)));
        return props;
    }

    /**
     * Marker class for ACME initialization operation.
     */
    public static class AcmeInitializer implements Startable {
    }
}
