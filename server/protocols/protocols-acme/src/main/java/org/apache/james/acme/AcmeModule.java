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

import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.inject.AbstractModule;
import com.google.inject.Provides;
import com.google.inject.Singleton;

/**
 * Guice module for ACME certificate management.
 * <p>
 * This module provides all the necessary bindings for the ACME
 * certificate management system, including:
 * <ul>
 *   <li>{@link AcmeConfiguration} - loaded from acme.properties</li>
 *   <li>{@link AcmeAccountManager} - for ACME account operations</li>
 *   <li>{@link Http01ChallengeHandler} - for HTTP-01 challenge responses</li>
 *   <li>{@link AcmeCertificateManager} - main certificate lifecycle service</li>
 * </ul>
 * </p>
 */
public class AcmeModule extends AbstractModule {
    private static final Logger LOGGER = LoggerFactory.getLogger(AcmeModule.class);
    private static final String DEFAULT_CONFIG_PATH = "conf/acme.properties";

    private final Path configurationPath;

    /**
     * Creates a new ACME module with the default configuration path.
     */
    public AcmeModule() {
        this(Path.of(DEFAULT_CONFIG_PATH));
    }

    /**
     * Creates a new ACME module with a custom configuration path.
     *
     * @param configurationPath path to the acme.properties file
     */
    public AcmeModule(Path configurationPath) {
        this.configurationPath = configurationPath;
    }

    @Override
    protected void configure() {
        bind(AcmeCertificateManager.class).to(DefaultAcmeCertificateManager.class);
    }

    /**
     * Provides the ACME configuration loaded from properties file.
     *
     * @return the ACME configuration
     */
    @Provides
    @Singleton
    public AcmeConfiguration provideConfiguration() {
        try {
            AcmeConfiguration config = AcmeConfiguration.from(configurationPath);
            LOGGER.info("ACME configuration loaded: enabled={}, domain={}",
                config.isEnabled(), config.getDomain());
            return config;
        } catch (AcmeConfigurationException e) {
            LOGGER.error("Failed to load ACME configuration, using disabled defaults", e);
            return AcmeConfiguration.builder().buildUnchecked();
        }
    }

    /**
     * Provides the ACME account manager.
     *
     * @param configuration the ACME configuration
     * @return the account manager
     */
    @Provides
    @Singleton
    public AcmeAccountManager provideAccountManager(AcmeConfiguration configuration) {
        return new AcmeAccountManager(configuration);
    }

    /**
     * Provides the HTTP-01 challenge handler.
     *
     * @param configuration the ACME configuration
     * @return the challenge handler
     */
    @Provides
    @Singleton
    public Http01ChallengeHandler provideChallengeHandler(AcmeConfiguration configuration) {
        return new Http01ChallengeHandler(configuration);
    }
}
