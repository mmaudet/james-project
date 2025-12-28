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

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.RuntimeMXBean;
import java.net.InetAddress;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

import jakarta.inject.Inject;

import org.apache.james.webadmin.Routes;
import org.apache.james.webadmin.dto.ServerInfoDto;
import org.apache.james.webadmin.utils.JsonTransformer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import spark.Request;
import spark.Response;
import spark.Service;

/**
 * Provides server information endpoint for the WebAdmin UI.
 * <p>
 * Exposes:
 * <ul>
 *   <li>GET /admin/api/server-info - Server version, JVM, OS, and memory information</li>
 * </ul>
 * </p>
 */
public class ServerInfoRoutes implements Routes {
    private static final Logger LOGGER = LoggerFactory.getLogger(ServerInfoRoutes.class);

    public static final String BASE_PATH = "/admin/api/server-info";

    private final JsonTransformer jsonTransformer;
    private final Instant startTime;

    @Inject
    public ServerInfoRoutes(JsonTransformer jsonTransformer) {
        this.jsonTransformer = jsonTransformer;
        this.startTime = Instant.ofEpochMilli(ManagementFactory.getRuntimeMXBean().getStartTime());
    }

    @Override
    public String getBasePath() {
        return BASE_PATH;
    }

    @Override
    public void define(Service service) {
        service.get(BASE_PATH, this::getServerInfo, jsonTransformer);
    }

    private ServerInfoDto getServerInfo(Request request, Response response) {
        LOGGER.debug("Getting server info");

        RuntimeMXBean runtimeBean = ManagementFactory.getRuntimeMXBean();
        MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
        Runtime runtime = Runtime.getRuntime();

        String hostname = getHostname();
        long uptimeSeconds = runtimeBean.getUptime() / 1000;

        ServerInfoDto.OsInfoDto osInfo = new ServerInfoDto.OsInfoDto(
            System.getProperty("os.name"),
            System.getProperty("os.version"),
            System.getProperty("os.arch")
        );

        long heapUsed = memoryBean.getHeapMemoryUsage().getUsed();
        long heapMax = memoryBean.getHeapMemoryUsage().getMax();
        long nonHeapUsed = memoryBean.getNonHeapMemoryUsage().getUsed();

        ServerInfoDto.MemoryInfoDto memoryInfo = new ServerInfoDto.MemoryInfoDto(
            heapUsed,
            heapMax,
            nonHeapUsed
        );

        return new ServerInfoDto(
            getJamesVersion(),
            System.getProperty("java.version"),
            hostname,
            formatInstant(startTime),
            uptimeSeconds,
            osInfo,
            memoryInfo
        );
    }

    private String getJamesVersion() {
        Package pkg = getClass().getPackage();
        String version = pkg != null ? pkg.getImplementationVersion() : null;
        if (version == null) {
            version = System.getProperty("james.version", "3.10.0-SNAPSHOT");
        }
        return version;
    }

    private String getHostname() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            LOGGER.debug("Could not determine hostname", e);
            return "unknown";
        }
    }

    private String formatInstant(Instant instant) {
        return DateTimeFormatter.ISO_INSTANT.format(instant.atOffset(ZoneOffset.UTC));
    }
}
