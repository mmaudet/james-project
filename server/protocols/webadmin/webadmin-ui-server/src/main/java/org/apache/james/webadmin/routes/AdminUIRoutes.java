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

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import jakarta.inject.Inject;

import org.apache.james.webadmin.PublicRoutes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import spark.Request;
import spark.Response;
import spark.Service;

/**
 * Serves the WebAdmin React UI static files.
 * <p>
 * Handles:
 * <ul>
 *   <li>/admin/* - SPA routes (serve index.html)</li>
 *   <li>/admin/assets/* - Static assets (JS, CSS)</li>
 *   <li>/ - Redirect to /admin/</li>
 * </ul>
 * </p>
 */
public class AdminUIRoutes implements PublicRoutes {
    private static final Logger LOGGER = LoggerFactory.getLogger(AdminUIRoutes.class);

    public static final String BASE_PATH = "/admin";
    private static final String ASSETS_PREFIX = "/admin/assets";
    private static final String RESOURCE_BASE = "/webadmin-ui";

    private static final Map<String, String> CONTENT_TYPES = Map.of(
        ".html", "text/html; charset=utf-8",
        ".js", "application/javascript",
        ".css", "text/css",
        ".json", "application/json",
        ".png", "image/png",
        ".svg", "image/svg+xml",
        ".ico", "image/x-icon",
        ".woff", "font/woff",
        ".woff2", "font/woff2"
    );

    private final String indexHtml;
    private final boolean uiAvailable;

    @Inject
    public AdminUIRoutes() {
        this.indexHtml = loadIndexHtml();
        this.uiAvailable = indexHtml != null;
        if (uiAvailable) {
            LOGGER.info("WebAdmin UI initialized successfully");
        } else {
            LOGGER.warn("WebAdmin UI assets not found in classpath. UI will not be available.");
        }
    }

    private String loadIndexHtml() {
        try (InputStream is = getClass().getResourceAsStream(RESOURCE_BASE + "/index.html")) {
            if (is == null) {
                return null;
            }
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOGGER.error("Failed to load WebAdmin UI index.html", e);
            return null;
        }
    }

    @Override
    public String getBasePath() {
        return BASE_PATH;
    }

    @Override
    public void define(Service service) {
        service.get(ASSETS_PREFIX + "/*", this::serveAsset);
        service.get("/admin/favicon.ico", this::serveFavicon);
        service.get("/admin", this::serveIndex);
        service.get("/admin/", this::serveIndex);
        service.get("/admin/*", this::serveIndexForSpaRoutes);
    }

    private Object serveIndex(Request request, Response response) {
        if (!uiAvailable) {
            response.status(503);
            response.type("text/plain");
            return "WebAdmin UI is not available. Please ensure the webadmin-ui module is included.";
        }

        response.type("text/html; charset=utf-8");
        return indexHtml;
    }

    private Object serveIndexForSpaRoutes(Request request, Response response) {
        String path = request.pathInfo();
        if (path != null && path.startsWith(ASSETS_PREFIX)) {
            return serveAsset(request, response);
        }
        return serveIndex(request, response);
    }

    private Object serveAsset(Request request, Response response) {
        String path = request.pathInfo();
        if (path == null) {
            // Fallback: try to get the path from the URI
            path = request.uri();
        }
        if (path == null || !path.startsWith("/admin")) {
            response.status(404);
            return "Not found";
        }
        String resourcePath = RESOURCE_BASE + path.substring("/admin".length());

        try (InputStream is = getClass().getResourceAsStream(resourcePath)) {
            if (is == null) {
                response.status(404);
                return "Not found: " + path;
            }

            String contentType = getContentType(path);
            response.type(contentType);

            response.header("Cache-Control", "public, max-age=31536000, immutable");

            return is.readAllBytes();
        } catch (IOException e) {
            LOGGER.error("Failed to serve asset: {}", path, e);
            response.status(500);
            return "Error serving asset";
        }
    }

    private Object serveFavicon(Request request, Response response) {
        try (InputStream is = getClass().getResourceAsStream(RESOURCE_BASE + "/favicon.ico")) {
            if (is == null) {
                response.status(404);
                return "";
            }
            response.type("image/x-icon");
            response.header("Cache-Control", "public, max-age=86400");
            return is.readAllBytes();
        } catch (IOException e) {
            LOGGER.debug("Favicon not found or error serving it");
            response.status(404);
            return "";
        }
    }

    private String getContentType(String path) {
        return CONTENT_TYPES.entrySet().stream()
            .filter(e -> path.endsWith(e.getKey()))
            .map(Map.Entry::getValue)
            .findFirst()
            .orElse("application/octet-stream");
    }

    public boolean isUiAvailable() {
        return uiAvailable;
    }
}
