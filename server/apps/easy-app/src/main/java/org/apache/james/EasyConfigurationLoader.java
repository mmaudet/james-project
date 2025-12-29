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

package org.apache.james;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Utility class to load and validate configuration from environment variables.
 * <p>
 * This class provides helper methods to read environment variables with defaults,
 * validate required configurations, and generate helpful error messages for
 * Easy Deploy users.
 * </p>
 */
public class EasyConfigurationLoader {
    private static final Logger LOGGER = LoggerFactory.getLogger(EasyConfigurationLoader.class);

    /**
     * Environment variable names.
     */
    public static final String ENV_JAMES_DOMAIN = "JAMES_DOMAIN";
    public static final String ENV_JAMES_HOSTNAME = "JAMES_HOSTNAME";
    public static final String ENV_ACME_ENABLED = "ACME_ENABLED";
    public static final String ENV_ACME_EMAIL = "ACME_EMAIL";
    public static final String ENV_ACME_PROVIDER = "ACME_PROVIDER";
    public static final String ENV_OAUTH_ENABLED = "OAUTH_ENABLED";
    public static final String ENV_OAUTH_ISSUER = "OAUTH_ISSUER";
    public static final String ENV_OAUTH_CLIENT_ID = "OAUTH_CLIENT_ID";
    public static final String ENV_OAUTH_CLIENT_SECRET = "OAUTH_CLIENT_SECRET";
    public static final String ENV_DATABASE_TYPE = "DATABASE_TYPE";
    public static final String ENV_DATABASE_HOST = "DATABASE_HOST";
    public static final String ENV_DATABASE_NAME = "DATABASE_NAME";
    public static final String ENV_DATABASE_USER = "DATABASE_USER";
    public static final String ENV_DATABASE_PASSWORD = "DATABASE_PASSWORD";
    public static final String ENV_WEBADMIN_ADMIN_PASSWORD = "WEBADMIN_ADMIN_PASSWORD";

    /**
     * Database types supported.
     */
    public enum DatabaseType {
        H2,
        POSTGRESQL
    }

    /**
     * Get an environment variable value, or return the default.
     *
     * @param name the environment variable name
     * @param defaultValue the default value if not set
     * @return the environment variable value or default
     */
    public static String getEnv(String name, String defaultValue) {
        String value = System.getenv(name);
        if (value == null || value.isEmpty()) {
            LOGGER.debug("Environment variable {} not set, using default: {}", name, defaultValue);
            return defaultValue;
        }
        return value;
    }

    /**
     * Get an environment variable value.
     *
     * @param name the environment variable name
     * @return Optional containing the value if set
     */
    public static Optional<String> getEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(value);
    }

    /**
     * Get a required environment variable value.
     *
     * @param name the environment variable name
     * @return the environment variable value
     * @throws IllegalStateException if the variable is not set
     */
    public static String getRequiredEnv(String name) {
        return getEnv(name).orElseThrow(() ->
            new IllegalStateException("Required environment variable " + name + " is not set"));
    }

    /**
     * Get a boolean environment variable value.
     *
     * @param name the environment variable name
     * @param defaultValue the default value if not set
     * @return true if value is "true" or "1", false otherwise
     */
    public static boolean getEnvBoolean(String name, boolean defaultValue) {
        String value = System.getenv(name);
        if (value == null || value.isEmpty()) {
            return defaultValue;
        }
        return "true".equalsIgnoreCase(value) || "1".equals(value);
    }

    /**
     * Check if ACME is enabled.
     */
    public static boolean isAcmeEnabled() {
        return getEnvBoolean(ENV_ACME_ENABLED, false);
    }

    /**
     * Check if OAuth is enabled.
     */
    public static boolean isOAuthEnabled() {
        return getEnvBoolean(ENV_OAUTH_ENABLED, false);
    }

    /**
     * Get the database type.
     */
    public static DatabaseType getDatabaseType() {
        String type = getEnv(ENV_DATABASE_TYPE, "h2");
        if ("postgresql".equalsIgnoreCase(type) || "postgres".equalsIgnoreCase(type)) {
            return DatabaseType.POSTGRESQL;
        }
        return DatabaseType.H2;
    }

    /**
     * Get the James domain.
     */
    public static String getJamesDomain() {
        return getEnv(ENV_JAMES_DOMAIN, "localhost");
    }

    /**
     * Get the James hostname.
     */
    public static String getJamesHostname() {
        return getEnv(ENV_JAMES_HOSTNAME, "localhost");
    }

    /**
     * Validate all required configuration based on enabled features.
     *
     * @throws IllegalStateException if configuration is invalid
     */
    public static void validateConfiguration() {
        StringBuilder errors = new StringBuilder();

        // Validate ACME config if enabled
        if (isAcmeEnabled()) {
            if (getEnv(ENV_ACME_EMAIL).isEmpty()) {
                errors.append("ACME is enabled but ").append(ENV_ACME_EMAIL).append(" is not set\n");
            }
            if (getEnv(ENV_JAMES_HOSTNAME).isEmpty()) {
                errors.append("ACME is enabled but ").append(ENV_JAMES_HOSTNAME).append(" is not set\n");
            }
        }

        // Validate OAuth config if enabled
        if (isOAuthEnabled()) {
            if (getEnv(ENV_OAUTH_ISSUER).isEmpty()) {
                errors.append("OAuth is enabled but ").append(ENV_OAUTH_ISSUER).append(" is not set\n");
            }
        }

        // Validate database config if using PostgreSQL
        if (getDatabaseType() == DatabaseType.POSTGRESQL) {
            if (getEnv(ENV_DATABASE_HOST).isEmpty()) {
                errors.append("PostgreSQL is configured but ").append(ENV_DATABASE_HOST).append(" is not set\n");
            }
        }

        if (errors.length() > 0) {
            throw new IllegalStateException("Configuration errors:\n" + errors);
        }

        LOGGER.info("Configuration validated successfully");
        LOGGER.info("  Domain: {}", getJamesDomain());
        LOGGER.info("  Hostname: {}", getJamesHostname());
        LOGGER.info("  ACME: {}", isAcmeEnabled() ? "enabled" : "disabled");
        LOGGER.info("  OAuth: {}", isOAuthEnabled() ? "enabled" : "disabled");
        LOGGER.info("  Database: {}", getDatabaseType());
    }

    /**
     * Get the database JDBC URL based on configuration.
     */
    public static String getDatabaseUrl() {
        if (getDatabaseType() == DatabaseType.POSTGRESQL) {
            String host = getEnv(ENV_DATABASE_HOST, "localhost");
            String name = getEnv(ENV_DATABASE_NAME, "james");
            return "jdbc:postgresql://" + host + ":5432/" + name;
        }
        // H2 embedded database
        return "jdbc:h2:file:/var/james/data/james;AUTO_SERVER=TRUE";
    }

    /**
     * Get the database driver class name.
     */
    public static String getDatabaseDriver() {
        if (getDatabaseType() == DatabaseType.POSTGRESQL) {
            return "org.postgresql.Driver";
        }
        return "org.h2.Driver";
    }
}
