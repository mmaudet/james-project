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
package org.apache.james.webadmin.dto;

import java.time.Instant;

import org.apache.james.acme.AcmeActivityLog;

/**
 * DTO representing a single ACME activity log entry.
 */
public record AcmeLogEntryDto(
    Instant timestamp,
    String level,
    String message
) {
    /**
     * Create a DTO from an activity log entry.
     *
     * @param entry the log entry
     * @return the DTO representation
     */
    public static AcmeLogEntryDto from(AcmeActivityLog.LogEntry entry) {
        return new AcmeLogEntryDto(
            entry.timestamp(),
            entry.level().name(),
            entry.message()
        );
    }

    /**
     * Get the timestamp.
     */
    public Instant getTimestamp() {
        return timestamp;
    }

    /**
     * Get the log level.
     */
    public String getLevel() {
        return level;
    }

    /**
     * Get the message.
     */
    public String getMessage() {
        return message;
    }
}
