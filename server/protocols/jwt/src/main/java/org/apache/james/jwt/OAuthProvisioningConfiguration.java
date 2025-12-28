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

package org.apache.james.jwt;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import org.apache.commons.configuration2.HierarchicalConfiguration;
import org.apache.commons.configuration2.tree.ImmutableNode;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.MoreObjects;
import com.google.common.base.Preconditions;

/**
 * Configuration for OAuth user auto-provisioning.
 */
public class OAuthProvisioningConfiguration {

    /**
     * Default disabled configuration.
     */
    public static final OAuthProvisioningConfiguration DISABLED =
        new OAuthProvisioningConfiguration(false, Collections.emptyList());

    /**
     * Parse configuration from XML HierarchicalConfiguration.
     *
     * @param configuration The XML configuration node (userProvisioning section)
     * @return Parsed configuration
     */
    public static OAuthProvisioningConfiguration parse(HierarchicalConfiguration<ImmutableNode> configuration) {
        if (configuration == null) {
            return DISABLED;
        }

        boolean enabled = configuration.getBoolean("enabled", false);
        if (!enabled) {
            return DISABLED;
        }

        String allowedDomainsStr = configuration.getString("allowedDomains", "");
        List<String> allowedDomains = parseAllowedDomains(allowedDomainsStr);

        return new OAuthProvisioningConfiguration(enabled, allowedDomains);
    }

    private static List<String> parseAllowedDomains(String domainsStr) {
        if (domainsStr == null || domainsStr.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return Arrays.stream(domainsStr.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .collect(Collectors.toList());
    }

    @VisibleForTesting
    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private boolean enabled = false;
        private List<String> allowedDomains = Collections.emptyList();

        private Builder() {
        }

        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder allowedDomains(List<String> allowedDomains) {
            this.allowedDomains = Optional.ofNullable(allowedDomains)
                .orElse(Collections.emptyList());
            return this;
        }

        public Builder allowedDomains(String... domains) {
            this.allowedDomains = Arrays.asList(domains);
            return this;
        }

        public OAuthProvisioningConfiguration build() {
            return new OAuthProvisioningConfiguration(enabled, allowedDomains);
        }
    }

    private final boolean enabled;
    private final List<String> allowedDomains;

    private OAuthProvisioningConfiguration(boolean enabled, List<String> allowedDomains) {
        Preconditions.checkNotNull(allowedDomains, "allowedDomains cannot be null");
        this.enabled = enabled;
        this.allowedDomains = Collections.unmodifiableList(allowedDomains);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public List<String> getAllowedDomains() {
        return allowedDomains;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        OAuthProvisioningConfiguration that = (OAuthProvisioningConfiguration) o;
        return enabled == that.enabled && Objects.equals(allowedDomains, that.allowedDomains);
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, allowedDomains);
    }

    @Override
    public String toString() {
        return MoreObjects.toStringHelper(this)
            .add("enabled", enabled)
            .add("allowedDomains", allowedDomains)
            .toString();
    }
}
