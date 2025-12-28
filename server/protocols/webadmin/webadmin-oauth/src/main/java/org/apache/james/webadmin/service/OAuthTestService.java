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
package org.apache.james.webadmin.service;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.apache.james.jwt.OidcSASLConfiguration;
import org.apache.james.webadmin.dto.OAuthTestResultDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.auth0.jwk.Jwk;
import com.auth0.jwk.JwkProvider;
import com.auth0.jwk.UrlJwkProvider;

/**
 * Service for testing OIDC connectivity.
 */
public class OAuthTestService {

    private static final Logger LOGGER = LoggerFactory.getLogger(OAuthTestService.class);
    private static final int TIMEOUT_MS = 10000;

    /**
     * Test OIDC connectivity by checking all configured endpoints.
     *
     * @param config the OIDC configuration to test
     * @return test result DTO
     */
    public OAuthTestResultDto testOidcConnectivity(OidcSASLConfiguration config) {
        boolean issuerReachable = testUrl(config.getOidcConfigurationURL());
        boolean jwksReachable = testUrl(config.getJwksURL());

        int keyCount = 0;
        List<String> algorithms = new ArrayList<>();

        if (jwksReachable) {
            try {
                JwkProvider provider = new UrlJwkProvider(config.getJwksURL());
                List<Jwk> keys = fetchAllKeys(provider, config.getJwksURL());
                keyCount = keys.size();
                algorithms = extractAlgorithms(keys);
            } catch (Exception e) {
                LOGGER.warn("Failed to parse JWKS from {}", config.getJwksURL(), e);
            }
        }

        Optional<Boolean> introspectionReachable = config.getIntrospectionEndpoint()
            .map(this::testUrl);

        if (!issuerReachable || !jwksReachable) {
            StringBuilder errorMsg = new StringBuilder();
            if (!issuerReachable) {
                errorMsg.append("OIDC discovery endpoint unreachable. ");
            }
            if (!jwksReachable) {
                errorMsg.append("JWKS endpoint unreachable.");
            }
            return OAuthTestResultDto.failure(issuerReachable, jwksReachable, errorMsg.toString().trim());
        }

        return OAuthTestResultDto.success(issuerReachable, jwksReachable, keyCount, algorithms, introspectionReachable);
    }

    private boolean testUrl(URL url) {
        try {
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setRequestMethod("GET");
            int responseCode = conn.getResponseCode();
            boolean reachable = responseCode >= 200 && responseCode < 400;
            LOGGER.debug("URL {} responded with status {}", url, responseCode);
            return reachable;
        } catch (IOException e) {
            LOGGER.warn("Failed to reach URL {}: {}", url, e.getMessage());
            return false;
        }
    }

    private List<Jwk> fetchAllKeys(JwkProvider provider, URL jwksUrl) {
        List<Jwk> keys = new ArrayList<>();
        try {
            if (provider instanceof UrlJwkProvider urlProvider) {
                keys.addAll(urlProvider.getAll());
            }
        } catch (Exception e) {
            LOGGER.warn("Failed to fetch all keys from JWKS", e);
        }
        return keys;
    }

    private List<String> extractAlgorithms(List<Jwk> keys) {
        Set<String> algorithms = new HashSet<>();
        for (Jwk key : keys) {
            String alg = key.getAlgorithm();
            if (alg != null && !alg.isEmpty()) {
                algorithms.add(alg);
            }
        }
        if (algorithms.isEmpty()) {
            algorithms.add("RS256");
        }
        return new ArrayList<>(algorithms);
    }
}
