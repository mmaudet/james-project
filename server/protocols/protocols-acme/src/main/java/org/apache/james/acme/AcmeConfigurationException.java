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
 * Exception thrown when ACME configuration validation fails.
 * <p>
 * This includes missing required properties, invalid values,
 * or configuration inconsistencies.
 * </p>
 */
public class AcmeConfigurationException extends AcmeException {

    /**
     * Constructs a new configuration exception with the specified message.
     *
     * @param message the detail message describing the configuration error
     */
    public AcmeConfigurationException(String message) {
        super(message);
    }

    /**
     * Constructs a new configuration exception with the specified message and cause.
     *
     * @param message the detail message describing the configuration error
     * @param cause the underlying cause of this exception
     */
    public AcmeConfigurationException(String message, Throwable cause) {
        super(message, cause);
    }
}
