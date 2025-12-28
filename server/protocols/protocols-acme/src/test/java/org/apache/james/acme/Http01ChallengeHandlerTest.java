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
package org.apache.james.acme;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class Http01ChallengeHandlerTest {

    private static final int TEST_PORT = 18080;

    private Http01ChallengeHandler handler;
    private HttpClient httpClient;

    @BeforeEach
    void setUp() throws AcmeConfigurationException {
        AcmeConfiguration config = AcmeConfiguration.builder()
            .enabled(true)
            .domain("test.example.com")
            .email("test@example.com")
            .tosAccepted(true)
            .challengeHttpPort(TEST_PORT)
            .build();

        handler = new Http01ChallengeHandler(config);
        httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    }

    @AfterEach
    void tearDown() {
        if (handler != null) {
            handler.stop();
        }
    }

    @Test
    void shouldRegisterAndRetrieveChallenge() {
        String token = "test-token-123";
        String authorization = "test-token-123.thumbprint-abc";

        handler.registerChallenge(token, authorization);

        assertThat(handler.hasPendingChallenge(token)).isTrue();
        assertThat(handler.getAuthorization(token)).contains(authorization);
        assertThat(handler.getPendingChallengeCount()).isEqualTo(1);
    }

    @Test
    void shouldRemoveChallenge() {
        String token = "test-token-123";
        String authorization = "test-token-123.thumbprint-abc";

        handler.registerChallenge(token, authorization);
        handler.removeChallenge(token);

        assertThat(handler.hasPendingChallenge(token)).isFalse();
        assertThat(handler.getAuthorization(token)).isEmpty();
        assertThat(handler.getPendingChallengeCount()).isEqualTo(0);
    }

    @Test
    void shouldReturnEmptyForUnknownToken() {
        assertThat(handler.getAuthorization("unknown-token")).isEmpty();
        assertThat(handler.hasPendingChallenge("unknown-token")).isFalse();
    }

    @Test
    void shouldStartAndStopServer() throws AcmeException {
        assertThat(handler.isRunning()).isFalse();

        handler.start(TEST_PORT);
        assertThat(handler.isRunning()).isTrue();

        handler.stop();
        assertThat(handler.isRunning()).isFalse();
    }

    @Test
    void shouldRespondToChallengeRequest() throws AcmeException, IOException, InterruptedException {
        String token = "acme-challenge-token";
        String authorization = "acme-challenge-token.account-thumbprint";

        handler.registerChallenge(token, authorization);
        handler.start(TEST_PORT);

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("http://localhost:" + TEST_PORT + "/.well-known/acme-challenge/" + token))
            .GET()
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(HttpURLConnection.HTTP_OK);
        assertThat(response.body()).isEqualTo(authorization);
    }

    @Test
    void shouldReturn404ForUnknownChallenge() throws AcmeException, IOException, InterruptedException {
        handler.start(TEST_PORT);

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("http://localhost:" + TEST_PORT + "/.well-known/acme-challenge/unknown-token"))
            .GET()
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(HttpURLConnection.HTTP_NOT_FOUND);
    }

    @Test
    void shouldReturn404ForNonChallengePath() throws AcmeException, IOException, InterruptedException {
        handler.start(TEST_PORT);

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("http://localhost:" + TEST_PORT + "/some/other/path"))
            .GET()
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(HttpURLConnection.HTTP_NOT_FOUND);
    }

    @Test
    void shouldHandleMultipleChallenges() {
        handler.registerChallenge("token1", "auth1");
        handler.registerChallenge("token2", "auth2");
        handler.registerChallenge("token3", "auth3");

        assertThat(handler.getPendingChallengeCount()).isEqualTo(3);
        assertThat(handler.getAuthorization("token1")).contains("auth1");
        assertThat(handler.getAuthorization("token2")).contains("auth2");
        assertThat(handler.getAuthorization("token3")).contains("auth3");
    }

    @Test
    void shouldClearChallengesOnStop() throws AcmeException {
        handler.registerChallenge("token1", "auth1");
        handler.registerChallenge("token2", "auth2");
        handler.start(TEST_PORT);
        handler.stop();

        assertThat(handler.getPendingChallengeCount()).isEqualTo(0);
    }
}
