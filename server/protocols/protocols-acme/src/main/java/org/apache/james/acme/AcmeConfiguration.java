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

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Immutable configuration for ACME certificate management.
 * <p>
 * Loaded from acme.properties with environment variable override support.
 * Environment variables are named using the property key in uppercase with
 * dots replaced by underscores (e.g., acme.domain becomes ACME_DOMAIN).
 * </p>
 */
public class AcmeConfiguration {
    private static final Logger LOGGER = LoggerFactory.getLogger(AcmeConfiguration.class);

    /**
     * Standard ACME provider URIs mapped by friendly name.
     */
    public static final Map<String, String> PROVIDERS = Map.of(
        "letsencrypt", "acme://letsencrypt.org",
        "letsencrypt-staging", "acme://letsencrypt.org/staging",
        "zerossl", "https://acme.zerossl.com/v2/DV90",
        "buypass", "https://api.buypass.com/acme/directory",
        "buypass-test", "https://api.test4.buypass.no/acme/directory"
    );

    // Property keys
    private static final String PROP_ENABLED = "acme.enabled";
    private static final String PROP_DOMAIN = "acme.domain";
    private static final String PROP_EMAIL = "acme.email";
    private static final String PROP_PROVIDER = "acme.provider";
    private static final String PROP_KEYSTORE_PATH = "acme.keystore.path";
    private static final String PROP_KEYSTORE_PASSWORD = "acme.keystore.password";
    private static final String PROP_ACCOUNT_KEY_PATH = "acme.account.key.path";
    private static final String PROP_RENEWAL_DAYS = "acme.renewal.days-before-expiry";
    private static final String PROP_TOS_ACCEPTED = "acme.tos.accepted";
    private static final String PROP_CHALLENGE_PORT = "acme.challenge.http.port";
    private static final String PROP_ADDITIONAL_DOMAINS = "acme.domains.additional";

    // Default values
    private static final String DEFAULT_PROVIDER = "letsencrypt";
    private static final String DEFAULT_KEYSTORE_PATH = "conf/keystore.p12";
    private static final String DEFAULT_KEYSTORE_PASSWORD = "changeme";
    private static final String DEFAULT_ACCOUNT_KEY_PATH = "conf/acme-account.pem";
    private static final int DEFAULT_RENEWAL_DAYS = 30;
    private static final int DEFAULT_CHALLENGE_PORT = 80;

    private final boolean enabled;
    private final String domain;
    private final String email;
    private final String providerUri;
    private final Path keystorePath;
    private final String keystorePassword;
    private final Path accountKeyPath;
    private final int daysBeforeExpiryToRenew;
    private final boolean tosAccepted;
    private final int challengeHttpPort;
    private final List<String> additionalDomains;

    private AcmeConfiguration(Builder builder) {
        this.enabled = builder.enabled;
        this.domain = builder.domain;
        this.email = builder.email;
        this.providerUri = builder.providerUri;
        this.keystorePath = builder.keystorePath;
        this.keystorePassword = builder.keystorePassword;
        this.accountKeyPath = builder.accountKeyPath;
        this.daysBeforeExpiryToRenew = builder.daysBeforeExpiryToRenew;
        this.tosAccepted = builder.tosAccepted;
        this.challengeHttpPort = builder.challengeHttpPort;
        this.additionalDomains = Collections.unmodifiableList(builder.additionalDomains);
    }

    /**
     * Load configuration from a properties file path.
     *
     * @param propertiesPath path to the acme.properties file
     * @return the loaded configuration
     * @throws AcmeConfigurationException if loading or validation fails
     */
    public static AcmeConfiguration from(Path propertiesPath) throws AcmeConfigurationException {
        Properties properties = new Properties();

        if (Files.exists(propertiesPath)) {
            try (InputStream is = new FileInputStream(propertiesPath.toFile())) {
                properties.load(is);
            } catch (IOException e) {
                throw new AcmeConfigurationException("Failed to load ACME configuration from " + propertiesPath, e);
            }
        } else {
            LOGGER.info("ACME properties file not found at {}, using defaults and environment variables", propertiesPath);
        }

        return from(properties);
    }

    /**
     * Load configuration from Properties object with environment variable overrides.
     *
     * @param properties the properties to load from
     * @return the loaded configuration
     * @throws AcmeConfigurationException if validation fails
     */
    public static AcmeConfiguration from(Properties properties) throws AcmeConfigurationException {
        Builder builder = builder()
            .enabled(getBooleanProperty(properties, PROP_ENABLED, false))
            .domain(getProperty(properties, PROP_DOMAIN, null))
            .email(getProperty(properties, PROP_EMAIL, null))
            .provider(getProperty(properties, PROP_PROVIDER, DEFAULT_PROVIDER))
            .keystorePath(Path.of(getProperty(properties, PROP_KEYSTORE_PATH, DEFAULT_KEYSTORE_PATH)))
            .keystorePassword(getProperty(properties, PROP_KEYSTORE_PASSWORD, DEFAULT_KEYSTORE_PASSWORD))
            .accountKeyPath(Path.of(getProperty(properties, PROP_ACCOUNT_KEY_PATH, DEFAULT_ACCOUNT_KEY_PATH)))
            .daysBeforeExpiryToRenew(getIntProperty(properties, PROP_RENEWAL_DAYS, DEFAULT_RENEWAL_DAYS))
            .tosAccepted(getBooleanProperty(properties, PROP_TOS_ACCEPTED, false))
            .challengeHttpPort(getIntProperty(properties, PROP_CHALLENGE_PORT, DEFAULT_CHALLENGE_PORT));

        String additionalDomainsStr = getProperty(properties, PROP_ADDITIONAL_DOMAINS, "");
        if (!additionalDomainsStr.isEmpty()) {
            builder.additionalDomains(Arrays.asList(additionalDomainsStr.split(",")));
        }

        return builder.build();
    }

    /**
     * Create a new configuration builder.
     *
     * @return a new Builder instance
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Get a property value, checking environment variable first.
     */
    private static String getProperty(Properties properties, String key, String defaultValue) {
        String envKey = key.toUpperCase().replace('.', '_').replace('-', '_');
        String envValue = System.getenv(envKey);
        if (envValue != null && !envValue.isEmpty()) {
            LOGGER.debug("Using environment variable {} for {}", envKey, key);
            return envValue;
        }
        return properties.getProperty(key, defaultValue);
    }

    private static boolean getBooleanProperty(Properties properties, String key, boolean defaultValue) {
        String value = getProperty(properties, key, String.valueOf(defaultValue));
        return Boolean.parseBoolean(value);
    }

    private static int getIntProperty(Properties properties, String key, int defaultValue) {
        String value = getProperty(properties, key, String.valueOf(defaultValue));
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            LOGGER.warn("Invalid integer value '{}' for property {}, using default {}", value, key, defaultValue);
            return defaultValue;
        }
    }

    /**
     * Resolve provider name to URI.
     */
    private static String resolveProviderUri(String provider) {
        if (provider.startsWith("http://") || provider.startsWith("https://") || provider.startsWith("acme://")) {
            return provider;
        }
        return PROVIDERS.getOrDefault(provider.toLowerCase(), PROVIDERS.get(DEFAULT_PROVIDER));
    }

    /**
     * Whether ACME certificate management is enabled.
     *
     * @return true if ACME is enabled
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Primary domain for certificate request.
     *
     * @return the domain name
     */
    public String getDomain() {
        return domain;
    }

    /**
     * Contact email for ACME account.
     *
     * @return the email address
     */
    public String getEmail() {
        return email;
    }

    /**
     * ACME provider URI.
     *
     * @return the provider URI (e.g., "acme://letsencrypt.org")
     */
    public String getProviderUri() {
        return providerUri;
    }

    /**
     * Path to PKCS12 keystore for certificate storage.
     *
     * @return the keystore path
     */
    public Path getKeystorePath() {
        return keystorePath;
    }

    /**
     * Keystore password.
     *
     * @return the password
     */
    public String getKeystorePassword() {
        return keystorePassword;
    }

    /**
     * Path to store ACME account key.
     *
     * @return the account key file path
     */
    public Path getAccountKeyPath() {
        return accountKeyPath;
    }

    /**
     * Days before expiry to trigger renewal.
     *
     * @return the number of days
     */
    public int getDaysBeforeExpiryToRenew() {
        return daysBeforeExpiryToRenew;
    }

    /**
     * Whether Terms of Service have been accepted.
     *
     * @return true if ToS accepted
     */
    public boolean isTosAccepted() {
        return tosAccepted;
    }

    /**
     * HTTP port for challenge handler.
     *
     * @return the HTTP port (typically 80)
     */
    public int getChallengeHttpPort() {
        return challengeHttpPort;
    }

    /**
     * Optional additional Subject Alternative Names.
     *
     * @return list of additional domains
     */
    public List<String> getAdditionalDomains() {
        return additionalDomains;
    }

    /**
     * Get all domains (primary + additional).
     *
     * @return list of all domains for the certificate
     */
    public List<String> getAllDomains() {
        if (additionalDomains.isEmpty()) {
            return List.of(domain);
        }
        return List.of(
            java.util.stream.Stream.concat(
                java.util.stream.Stream.of(domain),
                additionalDomains.stream()
            ).toArray(String[]::new)
        );
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        AcmeConfiguration that = (AcmeConfiguration) o;
        return enabled == that.enabled &&
            daysBeforeExpiryToRenew == that.daysBeforeExpiryToRenew &&
            tosAccepted == that.tosAccepted &&
            challengeHttpPort == that.challengeHttpPort &&
            Objects.equals(domain, that.domain) &&
            Objects.equals(email, that.email) &&
            Objects.equals(providerUri, that.providerUri) &&
            Objects.equals(keystorePath, that.keystorePath) &&
            Objects.equals(accountKeyPath, that.accountKeyPath) &&
            Objects.equals(additionalDomains, that.additionalDomains);
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, domain, email, providerUri, keystorePath,
            daysBeforeExpiryToRenew, tosAccepted, challengeHttpPort, additionalDomains);
    }

    @Override
    public String toString() {
        return "AcmeConfiguration{" +
            "enabled=" + enabled +
            ", domain='" + domain + '\'' +
            ", email='" + email + '\'' +
            ", providerUri='" + providerUri + '\'' +
            ", keystorePath=" + keystorePath +
            ", accountKeyPath=" + accountKeyPath +
            ", daysBeforeExpiryToRenew=" + daysBeforeExpiryToRenew +
            ", tosAccepted=" + tosAccepted +
            ", challengeHttpPort=" + challengeHttpPort +
            ", additionalDomains=" + additionalDomains +
            '}';
    }

    /**
     * Builder for AcmeConfiguration.
     */
    public static class Builder {
        private boolean enabled = false;
        private String domain;
        private String email;
        private String providerUri = PROVIDERS.get(DEFAULT_PROVIDER);
        private Path keystorePath = Path.of(DEFAULT_KEYSTORE_PATH);
        private String keystorePassword = DEFAULT_KEYSTORE_PASSWORD;
        private Path accountKeyPath = Path.of(DEFAULT_ACCOUNT_KEY_PATH);
        private int daysBeforeExpiryToRenew = DEFAULT_RENEWAL_DAYS;
        private boolean tosAccepted = false;
        private int challengeHttpPort = DEFAULT_CHALLENGE_PORT;
        private List<String> additionalDomains = Collections.emptyList();

        private Builder() {
        }

        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder domain(String domain) {
            this.domain = domain;
            return this;
        }

        public Builder email(String email) {
            this.email = email;
            return this;
        }

        public Builder provider(String provider) {
            this.providerUri = resolveProviderUri(provider);
            return this;
        }

        public Builder providerUri(String providerUri) {
            this.providerUri = providerUri;
            return this;
        }

        public Builder keystorePath(Path keystorePath) {
            this.keystorePath = keystorePath;
            return this;
        }

        public Builder keystorePassword(String keystorePassword) {
            this.keystorePassword = keystorePassword;
            return this;
        }

        public Builder accountKeyPath(Path accountKeyPath) {
            this.accountKeyPath = accountKeyPath;
            return this;
        }

        public Builder daysBeforeExpiryToRenew(int days) {
            this.daysBeforeExpiryToRenew = days;
            return this;
        }

        public Builder tosAccepted(boolean tosAccepted) {
            this.tosAccepted = tosAccepted;
            return this;
        }

        public Builder challengeHttpPort(int port) {
            this.challengeHttpPort = port;
            return this;
        }

        public Builder additionalDomains(List<String> domains) {
            this.additionalDomains = domains.stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
            return this;
        }

        /**
         * Build and validate the configuration.
         *
         * @return the validated configuration
         * @throws AcmeConfigurationException if validation fails
         */
        public AcmeConfiguration build() throws AcmeConfigurationException {
            if (enabled) {
                if (domain == null || domain.isBlank()) {
                    throw new AcmeConfigurationException("acme.domain is required when ACME is enabled");
                }
                if (email == null || email.isBlank()) {
                    throw new AcmeConfigurationException("acme.email is required when ACME is enabled");
                }
                if (!tosAccepted) {
                    throw new AcmeConfigurationException("acme.tos.accepted must be true to use ACME");
                }
                if (daysBeforeExpiryToRenew < 1 || daysBeforeExpiryToRenew > 90) {
                    throw new AcmeConfigurationException("acme.renewal.days-before-expiry must be between 1 and 90");
                }
                if (challengeHttpPort < 1 || challengeHttpPort > 65535) {
                    throw new AcmeConfigurationException("acme.challenge.http.port must be between 1 and 65535");
                }
            }
            return new AcmeConfiguration(this);
        }

        /**
         * Build without validation (for testing disabled configurations).
         *
         * @return the configuration without validation
         */
        public AcmeConfiguration buildUnchecked() {
            return new AcmeConfiguration(this);
        }
    }
}
