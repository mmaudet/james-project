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
package org.apache.james.webadmin.routes;

import jakarta.inject.Inject;

import org.apache.james.webadmin.Routes;
import org.apache.james.webadmin.service.LogService;
import org.apache.james.webadmin.utils.JsonTransformer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import spark.Request;
import spark.Response;
import spark.Service;

/**
 * Log viewing routes for the WebAdmin UI.
 * <p>
 * Exposes:
 * <ul>
 *   <li>GET /admin/api/logs - Get recent log entries with filtering</li>
 *   <li>GET /admin/api/logs/export - Export logs as JSON or text file</li>
 * </ul>
 * </p>
 */
public class LogRoutes implements Routes {
    private static final Logger LOGGER = LoggerFactory.getLogger(LogRoutes.class);

    public static final String BASE_PATH = "/admin/api/logs";
    private static final String EXPORT_PATH = BASE_PATH + "/export";

    private static final int DEFAULT_LIMIT = 100;

    private final LogService logService;
    private final JsonTransformer jsonTransformer;

    @Inject
    public LogRoutes(LogService logService, JsonTransformer jsonTransformer) {
        this.logService = logService;
        this.jsonTransformer = jsonTransformer;
    }

    @Override
    public String getBasePath() {
        return BASE_PATH;
    }

    @Override
    public void define(Service service) {
        service.get(BASE_PATH, this::getLogs, jsonTransformer);
        service.get(EXPORT_PATH, this::exportLogs);
    }

    private Object getLogs(Request request, Response response) {
        LOGGER.debug("Getting logs with filters");

        String level = request.queryParams("level");
        String component = request.queryParams("component");
        String limitStr = request.queryParams("limit");
        String since = request.queryParams("since");
        String search = request.queryParams("search");

        int limit = parseLimit(limitStr);

        return logService.getLogs(level, component, limit, since, search);
    }

    private Object exportLogs(Request request, Response response) {
        LOGGER.debug("Exporting logs");

        String format = request.queryParamOrDefault("format", "json");
        String level = request.queryParams("level");
        String component = request.queryParams("component");

        String content = logService.exportLogs(format, level, component);

        if ("text".equalsIgnoreCase(format)) {
            response.type("text/plain");
            response.header("Content-Disposition", "attachment; filename=james-logs.txt");
        } else {
            response.type("application/json");
            response.header("Content-Disposition", "attachment; filename=james-logs.json");
        }

        return content;
    }

    private int parseLimit(String limitStr) {
        if (limitStr == null || limitStr.isEmpty()) {
            return DEFAULT_LIMIT;
        }
        try {
            int limit = Integer.parseInt(limitStr);
            return limit > 0 ? limit : DEFAULT_LIMIT;
        } catch (NumberFormatException e) {
            LOGGER.debug("Invalid limit parameter: {}", limitStr);
            return DEFAULT_LIMIT;
        }
    }
}
