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

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Main service interface for ACME certificate lifecycle management.
 * <p>
 * This interface defines the contract for managing TLS certificates
 * via the ACME protocol. Implementations handle the full lifecycle
 * including account management, challenge responses, and certificate
 * storage.
 * </p>
 */
public interface AcmeCertificateManager {

    /**
     * Initialize ACME client and verify/create account.
     * <p>
     * Called during server startup if ACME is enabled.
     * This method sets up the ACME session, registers or retrieves
     * the account, and starts the challenge handler.
     * </p>
     *
     * @throws AcmeException if initialization fails
     */
    void initialize() throws AcmeException;

    /**
     * Request a new certificate for configured domain(s).
     * <p>
     * Handles the complete certificate request flow:
     * <ol>
     *   <li>Creates a new order with the ACME server</li>
     *   <li>Handles HTTP-01 challenge validation</li>
     *   <li>Downloads and stores the certificate</li>
     * </ol>
     * </p>
     *
     * @return Future completing with certificate info on success
     */
    CompletableFuture<CertificateInfo> requestCertificate();

    /**
     * Check if current certificate needs renewal based on configuration.
     * <p>
     * Returns true if:
     * <ul>
     *   <li>No certificate exists</li>
     *   <li>Certificate is expired</li>
     *   <li>Certificate expiry is within the configured renewal window</li>
     * </ul>
     * </p>
     *
     * @return true if certificate should be renewed
     */
    boolean needsRenewal();

    /**
     * Get information about currently stored certificate.
     *
     * @return certificate info if a valid certificate exists
     */
    Optional<CertificateInfo> getCurrentCertificate();

    /**
     * Get challenge response for HTTP-01 validation.
     * <p>
     * Called by the challenge handler servlet when the ACME server
     * requests validation.
     * </p>
     *
     * @param token challenge token from ACME server
     * @return authorization response if challenge is active
     */
    Optional<String> getChallengeResponse(String token);

    /**
     * Shutdown and cleanup resources.
     * <p>
     * Stops the challenge handler and releases any held resources.
     * </p>
     */
    void shutdown();
}
