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
package org.apache.james.modules.server;

import java.util.Optional;

import org.apache.james.jwt.InMemoryOAuthProvisionedUserStore;
import org.apache.james.jwt.OAuthProvisionedUserStore;
import org.apache.james.jwt.OAuthProvisioningConfiguration;
import org.apache.james.jwt.OidcSASLConfiguration;
import org.apache.james.webadmin.Routes;
import org.apache.james.webadmin.routes.OAuthRoutes;
import org.apache.james.webadmin.service.OAuthTestService;

import com.google.inject.AbstractModule;
import com.google.inject.Provides;
import com.google.inject.Singleton;
import com.google.inject.multibindings.Multibinder;

/**
 * Guice module for WebAdmin OAuth routes.
 */
public class OAuthRoutesModule extends AbstractModule {

    @Override
    protected void configure() {
        Multibinder<Routes> routesMultibinder = Multibinder.newSetBinder(binder(), Routes.class);
        routesMultibinder.addBinding().to(OAuthRoutes.class);

        bind(OAuthProvisionedUserStore.class).to(InMemoryOAuthProvisionedUserStore.class);
    }

    @Provides
    @Singleton
    OAuthTestService provideOAuthTestService() {
        return new OAuthTestService();
    }

    @Provides
    @Singleton
    OAuthProvisioningConfiguration provideOAuthProvisioningConfiguration() {
        return OAuthProvisioningConfiguration.DISABLED;
    }

    @Provides
    @Singleton
    InMemoryOAuthProvisionedUserStore provideInMemoryOAuthProvisionedUserStore() {
        return new InMemoryOAuthProvisionedUserStore();
    }

    @Provides
    @Singleton
    Optional<OidcSASLConfiguration> provideOidcSASLConfiguration() {
        // By default, return empty Optional - OAuth is not configured
        // When OAuth is configured via jmap.properties, this will be overridden
        return Optional.empty();
    }
}
