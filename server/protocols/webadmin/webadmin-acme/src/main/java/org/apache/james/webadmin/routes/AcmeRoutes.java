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

import java.util.Optional;
import java.util.Set;

import jakarta.inject.Inject;

import org.apache.james.acme.AcmeActivityLog;
import org.apache.james.acme.AcmeCertificateManager;
import org.apache.james.acme.AcmeConfiguration;
import org.apache.james.acme.AcmeRenewalScheduler;
import org.apache.james.acme.CertificateInfo;
import org.apache.james.acme.Http01ChallengeHandler;
import org.apache.james.acme.TlsReloadListener;
import org.apache.james.task.Task;
import org.apache.james.task.TaskManager;
import org.apache.james.webadmin.Routes;
import org.apache.james.webadmin.dto.AcmeLogsDto;
import org.apache.james.webadmin.dto.AcmeStatusDto;
import org.apache.james.webadmin.dto.CertificateInfoDto;
import org.apache.james.webadmin.service.AcmeRenewalTask;
import org.apache.james.webadmin.tasks.TaskFromRequest;
import org.apache.james.webadmin.utils.ErrorResponder;
import org.apache.james.webadmin.utils.ErrorResponder.ErrorType;
import org.apache.james.webadmin.utils.JsonTransformer;
import org.eclipse.jetty.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import spark.Request;
import spark.Response;
import spark.Service;

/**
 * WebAdmin routes for ACME certificate management.
 * <p>
 * Provides REST endpoints for:
 * <ul>
 *   <li>GET /acme/status - Get ACME service status and configuration</li>
 *   <li>GET /acme/certificate - Get current certificate information</li>
 *   <li>POST /acme/renew - Force certificate renewal (async task)</li>
 *   <li>GET /acme/logs - Get recent ACME activity logs</li>
 * </ul>
 * </p>
 */
public class AcmeRoutes implements Routes {
    private static final Logger LOGGER = LoggerFactory.getLogger(AcmeRoutes.class);

    public static final String BASE_PATH = "/acme";
    private static final String STATUS_PATH = BASE_PATH + "/status";
    private static final String CERTIFICATE_PATH = BASE_PATH + "/certificate";
    private static final String RENEW_PATH = BASE_PATH + "/renew";
    private static final String LOGS_PATH = BASE_PATH + "/logs";

    private static final int DEFAULT_LOG_LIMIT = 50;
    private static final int MAX_LOG_LIMIT = 500;

    private final AcmeCertificateManager certificateManager;
    private final AcmeConfiguration configuration;
    private final AcmeRenewalScheduler scheduler;
    private final Http01ChallengeHandler challengeHandler;
    private final AcmeActivityLog activityLog;
    private final Set<TlsReloadListener> tlsReloadListeners;
    private final TaskManager taskManager;
    private final JsonTransformer jsonTransformer;

    @Inject
    public AcmeRoutes(
            AcmeCertificateManager certificateManager,
            AcmeConfiguration configuration,
            AcmeRenewalScheduler scheduler,
            Http01ChallengeHandler challengeHandler,
            AcmeActivityLog activityLog,
            Set<TlsReloadListener> tlsReloadListeners,
            TaskManager taskManager,
            JsonTransformer jsonTransformer) {
        this.certificateManager = certificateManager;
        this.configuration = configuration;
        this.scheduler = scheduler;
        this.challengeHandler = challengeHandler;
        this.activityLog = activityLog;
        this.tlsReloadListeners = tlsReloadListeners;
        this.taskManager = taskManager;
        this.jsonTransformer = jsonTransformer;
    }

    @Override
    public String getBasePath() {
        return BASE_PATH;
    }

    @Override
    public void define(Service service) {
        service.get(STATUS_PATH, this::getStatus, jsonTransformer);
        service.get(CERTIFICATE_PATH, this::getCertificate, jsonTransformer);

        TaskFromRequest forceRenewTaskRequest = this::createRenewalTask;
        service.post(RENEW_PATH, forceRenewTaskRequest.asRoute(taskManager), jsonTransformer);

        service.get(LOGS_PATH, this::getLogs, jsonTransformer);
    }

    private AcmeStatusDto getStatus(Request request, Response response) {
        LOGGER.debug("Getting ACME status");
        return AcmeStatusDto.from(configuration, scheduler, challengeHandler);
    }

    private CertificateInfoDto getCertificate(Request request, Response response) {
        LOGGER.debug("Getting certificate info");

        if (!configuration.isEnabled()) {
            throw ErrorResponder.builder()
                .statusCode(HttpStatus.BAD_REQUEST_400)
                .type(ErrorType.INVALID_ARGUMENT)
                .message("ACME is not enabled")
                .haltError();
        }

        Optional<CertificateInfo> certOpt = certificateManager.getCurrentCertificate();

        if (certOpt.isEmpty()) {
            throw ErrorResponder.builder()
                .statusCode(HttpStatus.NOT_FOUND_404)
                .type(ErrorType.NOT_FOUND)
                .message("No certificate found")
                .haltError();
        }

        return CertificateInfoDto.from(certOpt.get(), configuration.getDaysBeforeExpiryToRenew());
    }

    private Task createRenewalTask(Request request) {
        LOGGER.info("Force renewal requested");

        if (!configuration.isEnabled()) {
            throw ErrorResponder.builder()
                .statusCode(HttpStatus.BAD_REQUEST_400)
                .type(ErrorType.INVALID_ARGUMENT)
                .message("ACME is not enabled")
                .haltError();
        }

        activityLog.info("Manual renewal requested via WebAdmin");

        return new AcmeRenewalTask(certificateManager, configuration, tlsReloadListeners);
    }

    private AcmeLogsDto getLogs(Request request, Response response) {
        LOGGER.debug("Getting ACME logs");

        int limit = parseLimitParameter(request);
        return AcmeLogsDto.from(activityLog.getRecentLogs(limit));
    }

    private int parseLimitParameter(Request request) {
        String limitParam = request.queryParams("limit");
        if (limitParam == null || limitParam.isEmpty()) {
            return DEFAULT_LOG_LIMIT;
        }

        try {
            int limit = Integer.parseInt(limitParam);
            if (limit < 1) {
                return DEFAULT_LOG_LIMIT;
            }
            return Math.min(limit, MAX_LOG_LIMIT);
        } catch (NumberFormatException e) {
            return DEFAULT_LOG_LIMIT;
        }
    }
}
