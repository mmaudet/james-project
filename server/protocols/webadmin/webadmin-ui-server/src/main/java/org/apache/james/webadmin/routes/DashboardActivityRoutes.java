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
import org.apache.james.webadmin.service.DashboardActivityService;
import org.apache.james.webadmin.utils.JsonTransformer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import spark.Request;
import spark.Response;
import spark.Service;

/**
 * Dashboard activity routes for the WebAdmin UI.
 * <p>
 * Exposes:
 * <ul>
 *   <li>GET /admin/api/dashboard/activity - Daily email activity statistics</li>
 *   <li>GET /admin/api/dashboard/top - Top senders or recipients</li>
 *   <li>GET /admin/api/dashboard/errors - Error summary by category</li>
 * </ul>
 * </p>
 */
public class DashboardActivityRoutes implements Routes {
    private static final Logger LOGGER = LoggerFactory.getLogger(DashboardActivityRoutes.class);

    public static final String BASE_PATH = "/admin/api/dashboard";
    private static final String ACTIVITY_PATH = BASE_PATH + "/activity";
    private static final String TOP_PATH = BASE_PATH + "/top";
    private static final String ERRORS_PATH = BASE_PATH + "/errors";

    private static final int DEFAULT_DAYS = 7;
    private static final int DEFAULT_LIMIT = 10;
    private static final int DEFAULT_HOURS = 24;

    private final DashboardActivityService activityService;
    private final JsonTransformer jsonTransformer;

    @Inject
    public DashboardActivityRoutes(DashboardActivityService activityService, JsonTransformer jsonTransformer) {
        this.activityService = activityService;
        this.jsonTransformer = jsonTransformer;
    }

    @Override
    public String getBasePath() {
        return BASE_PATH;
    }

    @Override
    public void define(Service service) {
        service.get(ACTIVITY_PATH, this::getActivity, jsonTransformer);
        service.get(TOP_PATH, this::getTop, jsonTransformer);
        service.get(ERRORS_PATH, this::getErrors, jsonTransformer);
    }

    private Object getActivity(Request request, Response response) {
        LOGGER.debug("Getting activity statistics");

        int days = parseIntParam(request.queryParams("days"), DEFAULT_DAYS);
        return activityService.getActivityStats(days);
    }

    private Object getTop(Request request, Response response) {
        LOGGER.debug("Getting top senders/recipients");

        String type = request.queryParamOrDefault("type", "senders");
        int limit = parseIntParam(request.queryParams("limit"), DEFAULT_LIMIT);

        return activityService.getTopStats(type, limit);
    }

    private Object getErrors(Request request, Response response) {
        LOGGER.debug("Getting error summary");

        int hours = parseIntParam(request.queryParams("hours"), DEFAULT_HOURS);
        return activityService.getErrorSummary(hours);
    }

    private int parseIntParam(String value, int defaultValue) {
        if (value == null || value.isEmpty()) {
            return defaultValue;
        }
        try {
            int parsed = Integer.parseInt(value);
            return parsed > 0 ? parsed : defaultValue;
        } catch (NumberFormatException e) {
            LOGGER.debug("Invalid integer parameter: {}", value);
            return defaultValue;
        }
    }
}
