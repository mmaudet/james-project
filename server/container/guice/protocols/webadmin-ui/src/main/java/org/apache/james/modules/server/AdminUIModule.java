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

import org.apache.james.webadmin.PublicRoutes;
import org.apache.james.webadmin.Routes;
import org.apache.james.webadmin.logging.WebAdminLogAppender;
import org.apache.james.webadmin.routes.AdminUIRoutes;
import org.apache.james.webadmin.routes.AuthRoutes;
import org.apache.james.webadmin.routes.DashboardActivityRoutes;
import org.apache.james.webadmin.routes.DashboardMetricsRoutes;
import org.apache.james.webadmin.routes.LogRoutes;
import org.apache.james.webadmin.routes.ServerInfoRoutes;
import org.apache.james.webadmin.service.DashboardActivityService;
import org.apache.james.webadmin.service.LogService;

import com.google.inject.AbstractModule;
import com.google.inject.Provides;
import com.google.inject.Scopes;
import com.google.inject.Singleton;
import com.google.inject.multibindings.Multibinder;

/**
 * Guice module for WebAdmin UI routes.
 * <p>
 * Binds:
 * <ul>
 *   <li>{@link AdminUIRoutes} - Serves React SPA static files</li>
 *   <li>{@link AuthRoutes} - Authentication endpoints</li>
 *   <li>{@link DashboardMetricsRoutes} - Dashboard API endpoints</li>
 *   <li>{@link ServerInfoRoutes} - Server info endpoint (Sprint 5)</li>
 *   <li>{@link LogRoutes} - Log viewing endpoints (Sprint 5)</li>
 *   <li>{@link DashboardActivityRoutes} - Activity statistics endpoints (Sprint 5)</li>
 * </ul>
 * </p>
 */
public class AdminUIModule extends AbstractModule {

    @Override
    protected void configure() {
        // LogService is provided by @Provides method below
        bind(DashboardActivityService.class).in(Scopes.SINGLETON);

        Multibinder<Routes> routesMultibinder = Multibinder.newSetBinder(binder(), Routes.class);
        routesMultibinder.addBinding().to(DashboardMetricsRoutes.class);
        routesMultibinder.addBinding().to(ServerInfoRoutes.class);
        routesMultibinder.addBinding().to(LogRoutes.class);
        routesMultibinder.addBinding().to(DashboardActivityRoutes.class);

        Multibinder<PublicRoutes> publicRoutesMultibinder = Multibinder.newSetBinder(binder(), PublicRoutes.class);
        publicRoutesMultibinder.addBinding().to(AdminUIRoutes.class);
        publicRoutesMultibinder.addBinding().to(AuthRoutes.class);
    }

    @Provides
    @Singleton
    LogService provideLogService() {
        LogService logService = new LogService();
        WebAdminLogAppender.setLogService(logService);
        return logService;
    }
}
