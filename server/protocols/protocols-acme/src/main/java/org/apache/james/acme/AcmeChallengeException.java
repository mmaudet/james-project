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

/**
 * Exception thrown when an ACME challenge fails.
 * <p>
 * This can occur during HTTP-01, DNS-01, or TLS-ALPN-01 challenge
 * validation when the ACME server cannot verify domain ownership.
 * </p>
 */
public class AcmeChallengeException extends AcmeException {

    /**
     * Constructs a new challenge exception with the specified message.
     *
     * @param message the detail message describing the challenge failure
     */
    public AcmeChallengeException(String message) {
        super(message);
    }

    /**
     * Constructs a new challenge exception with the specified message and cause.
     *
     * @param message the detail message describing the challenge failure
     * @param cause the underlying cause of this exception
     */
    public AcmeChallengeException(String message, Throwable cause) {
        super(message, cause);
    }
}
