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

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

class OAuthProvisioningConfigurationTest {

    @Test
    void disabledShouldHaveEnabledFalse() {
        OAuthProvisioningConfiguration config = OAuthProvisioningConfiguration.DISABLED;

        assertThat(config.isEnabled()).isFalse();
    }

    @Test
    void disabledShouldHaveEmptyAllowedDomains() {
        OAuthProvisioningConfiguration config = OAuthProvisioningConfiguration.DISABLED;

        assertThat(config.getAllowedDomains()).isEmpty();
    }

    @Test
    void builderShouldCreateEnabledConfiguration() {
        OAuthProvisioningConfiguration config = OAuthProvisioningConfiguration.builder()
            .enabled(true)
            .build();

        assertThat(config.isEnabled()).isTrue();
    }

    @Test
    void builderShouldSupportAllowedDomainsList() {
        OAuthProvisioningConfiguration config = OAuthProvisioningConfiguration.builder()
            .enabled(true)
            .allowedDomains(Arrays.asList("example.com", "test.local"))
            .build();

        assertThat(config.getAllowedDomains())
            .containsExactly("example.com", "test.local");
    }

    @Test
    void builderShouldSupportAllowedDomainsVarargs() {
        OAuthProvisioningConfiguration config = OAuthProvisioningConfiguration.builder()
            .enabled(true)
            .allowedDomains("example.com", "test.local")
            .build();

        assertThat(config.getAllowedDomains())
            .containsExactly("example.com", "test.local");
    }

    @Test
    void builderShouldDefaultToEmptyAllowedDomains() {
        OAuthProvisioningConfiguration config = OAuthProvisioningConfiguration.builder()
            .enabled(true)
            .build();

        assertThat(config.getAllowedDomains()).isEmpty();
    }

    @Test
    void equalsShouldWorkCorrectly() {
        OAuthProvisioningConfiguration config1 = OAuthProvisioningConfiguration.builder()
            .enabled(true)
            .allowedDomains("example.com")
            .build();

        OAuthProvisioningConfiguration config2 = OAuthProvisioningConfiguration.builder()
            .enabled(true)
            .allowedDomains("example.com")
            .build();

        assertThat(config1).isEqualTo(config2);
    }

    @Test
    void hashCodeShouldBeConsistent() {
        OAuthProvisioningConfiguration config1 = OAuthProvisioningConfiguration.builder()
            .enabled(true)
            .allowedDomains("example.com")
            .build();

        OAuthProvisioningConfiguration config2 = OAuthProvisioningConfiguration.builder()
            .enabled(true)
            .allowedDomains("example.com")
            .build();

        assertThat(config1.hashCode()).isEqualTo(config2.hashCode());
    }

    @Test
    void toStringShouldContainRelevantInfo() {
        OAuthProvisioningConfiguration config = OAuthProvisioningConfiguration.builder()
            .enabled(true)
            .allowedDomains("example.com")
            .build();

        assertThat(config.toString())
            .contains("enabled=true")
            .contains("example.com");
    }

    @Test
    void allowedDomainsShouldBeImmutable() {
        OAuthProvisioningConfiguration config = OAuthProvisioningConfiguration.builder()
            .enabled(true)
            .allowedDomains("example.com")
            .build();

        assertThat(config.getAllowedDomains())
            .isUnmodifiable();
    }
}
