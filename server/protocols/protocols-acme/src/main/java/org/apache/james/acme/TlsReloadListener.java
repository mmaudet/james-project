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

import java.nio.file.Path;

/**
 * Interface for components that need to be notified when TLS configuration changes.
 * <p>
 * Protocol servers (SMTP, IMAP, etc.) can implement this interface to reload
 * their SSL context when a certificate is renewed without restarting the server.
 * </p>
 * <p>
 * Implementations should handle the reload gracefully, ensuring existing connections
 * continue to work while new connections use the updated certificate.
 * </p>
 */
public interface TlsReloadListener {

    /**
     * Called when the TLS certificate has been renewed and stored in the keystore.
     * <p>
     * Implementations should reload their SSL context from the keystore at the
     * given path using the provided password.
     * </p>
     *
     * @param keystorePath path to the updated PKCS12 keystore file
     * @param keystorePassword password for the keystore
     */
    void onTlsConfigurationChanged(Path keystorePath, String keystorePassword);
}
