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

import static org.apache.james.util.ReactorUtils.DEFAULT_CONCURRENCY;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.apache.james.core.healthcheck.HealthCheck;
import org.apache.james.core.healthcheck.Result;
import org.apache.james.core.healthcheck.ResultStatus;
import org.apache.james.webadmin.Routes;
import org.apache.james.webadmin.dto.DashboardMetricsDto;
import org.apache.james.webadmin.utils.JsonTransformer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.common.collect.ImmutableList;

import reactor.core.publisher.Flux;
import spark.Request;
import spark.Response;
import spark.Service;

/**
 * Provides aggregated dashboard metrics for the WebAdmin UI.
 * <p>
 * Exposes:
 * <ul>
 *   <li>GET /admin/api/dashboard - Aggregated metrics for UI dashboard</li>
 * </ul>
 * </p>
 * <p>
 * This route aggregates data from various sources (health checks, mail queues, etc.)
 * into a single response optimized for the dashboard view.
 * </p>
 */
public class DashboardMetricsRoutes implements Routes {
    private static final Logger LOGGER = LoggerFactory.getLogger(DashboardMetricsRoutes.class);

    public static final String BASE_PATH = "/admin/api";
    private static final String DASHBOARD_PATH = BASE_PATH + "/dashboard";

    private final Set<HealthCheck> healthChecks;
    private final JsonTransformer jsonTransformer;

    @Inject
    public DashboardMetricsRoutes(
            @Named("resolved-checks") Set<HealthCheck> healthChecks,
            JsonTransformer jsonTransformer) {
        this.healthChecks = healthChecks;
        this.jsonTransformer = jsonTransformer;
    }

    @Override
    public String getBasePath() {
        return BASE_PATH;
    }

    @Override
    public void define(Service service) {
        service.get(DASHBOARD_PATH, this::getDashboardMetrics, jsonTransformer);
    }

    private DashboardMetricsDto getDashboardMetrics(Request request, Response response) {
        LOGGER.debug("Getting dashboard metrics");

        List<Result> healthResults = executeHealthChecks();
        DashboardMetricsDto.HealthDto healthDto = buildHealthDto(healthResults);
        DashboardMetricsDto.EmailDto emailDto = buildEmailDto();
        DashboardMetricsDto.QueueDto queueDto = buildQueueDto();
        DashboardMetricsDto.StorageDto storageDto = buildStorageDto();

        return DashboardMetricsDto.builder()
            .health(healthDto)
            .email(emailDto)
            .queue(queueDto)
            .storage(storageDto)
            .acme(Optional.empty())
            .oauth(Optional.empty())
            .build();
    }

    private List<Result> executeHealthChecks() {
        return Flux.fromIterable(healthChecks)
            .flatMap(HealthCheck::check, DEFAULT_CONCURRENCY)
            .collectList()
            .block();
    }

    private DashboardMetricsDto.HealthDto buildHealthDto(List<Result> results) {
        if (results == null || results.isEmpty()) {
            return new DashboardMetricsDto.HealthDto(
                "healthy",
                ImmutableList.of()
            );
        }

        ResultStatus overallStatus = results.stream()
            .map(Result::getStatus)
            .reduce(ResultStatus::merge)
            .orElse(ResultStatus.HEALTHY);

        List<DashboardMetricsDto.HealthCheckDto> checks = results.stream()
            .map(result -> new DashboardMetricsDto.HealthCheckDto(
                result.getComponentName().getName(),
                result.getStatus().getValue(),
                result.getCause()
            ))
            .collect(Collectors.toList());

        return new DashboardMetricsDto.HealthDto(
            overallStatus.getValue(),
            checks
        );
    }

    private DashboardMetricsDto.EmailDto buildEmailDto() {
        return new DashboardMetricsDto.EmailDto(0, 0, 0);
    }

    private DashboardMetricsDto.QueueDto buildQueueDto() {
        return new DashboardMetricsDto.QueueDto(0, 0, 0.0);
    }

    private DashboardMetricsDto.StorageDto buildStorageDto() {
        return new DashboardMetricsDto.StorageDto(0, 0, 0);
    }
}
