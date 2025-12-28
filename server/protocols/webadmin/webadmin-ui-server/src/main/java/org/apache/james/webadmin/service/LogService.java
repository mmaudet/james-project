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

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.stream.Collectors;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import org.apache.james.webadmin.dto.LogEntryDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jdk8.Jdk8Module;

/**
 * Service for managing log entries in a ring buffer.
 * <p>
 * Stores recent log entries in memory for real-time viewing via the WebAdmin UI.
 * Uses a bounded buffer to prevent memory exhaustion.
 * </p>
 */
@Singleton
public class LogService {
    private static final Logger LOGGER = LoggerFactory.getLogger(LogService.class);

    public static final int MAX_BUFFER_SIZE = 10000;
    private static final int DEFAULT_LIMIT = 100;

    private final ConcurrentLinkedDeque<LogEntry> logBuffer;
    private final ObjectMapper objectMapper;

    @Inject
    public LogService() {
        this.logBuffer = new ConcurrentLinkedDeque<>();
        this.objectMapper = new ObjectMapper()
            .registerModule(new Jdk8Module());
    }

    /**
     * Adds a log entry to the buffer.
     * If the buffer exceeds MAX_BUFFER_SIZE, the oldest entries are removed.
     *
     * @param entry the log entry to add
     */
    public void addLog(LogEntry entry) {
        logBuffer.addLast(entry);
        while (logBuffer.size() > MAX_BUFFER_SIZE) {
            logBuffer.pollFirst();
        }
    }

    /**
     * Retrieves filtered log entries.
     *
     * @param level     filter by log level (TRACE, DEBUG, INFO, WARN, ERROR)
     * @param component filter by component (smtp, imap, acme, oauth, queue, core)
     * @param limit     maximum number of entries to return
     * @param since     only return entries after this ISO timestamp
     * @param search    search text to filter messages
     * @return list of matching log entries as DTOs
     */
    public List<LogEntryDto> getLogs(String level, String component, int limit, String since, String search) {
        int effectiveLimit = limit > 0 ? limit : DEFAULT_LIMIT;
        Instant sinceInstant = parseSince(since);

        return logBuffer.stream()
            .filter(e -> e.matchesLevel(level))
            .filter(e -> e.matchesComponent(component))
            .filter(e -> e.isAfter(sinceInstant))
            .filter(e -> e.matchesSearch(search))
            .sorted((a, b) -> b.timestamp().compareTo(a.timestamp()))
            .limit(effectiveLimit)
            .map(this::toDto)
            .collect(Collectors.toList());
    }

    /**
     * Exports logs in the specified format.
     *
     * @param format    output format ("json" or "text")
     * @param level     filter by log level
     * @param component filter by component
     * @return formatted log output
     */
    public String exportLogs(String format, String level, String component) {
        List<LogEntryDto> logs = getLogs(level, component, MAX_BUFFER_SIZE, null, null);

        if ("text".equalsIgnoreCase(format)) {
            return formatAsText(logs);
        }
        return formatAsJson(logs);
    }

    /**
     * Returns the current number of entries in the buffer.
     */
    public int getBufferSize() {
        return logBuffer.size();
    }

    /**
     * Clears all log entries from the buffer.
     */
    public void clearLogs() {
        logBuffer.clear();
    }

    private Instant parseSince(String since) {
        if (since == null || since.isEmpty()) {
            return null;
        }
        try {
            return Instant.parse(since);
        } catch (DateTimeParseException e) {
            LOGGER.debug("Could not parse 'since' parameter: {}", since);
            return null;
        }
    }

    private LogEntryDto toDto(LogEntry entry) {
        return new LogEntryDto(
            formatInstant(entry.timestamp()),
            entry.level(),
            entry.component(),
            entry.thread(),
            entry.message(),
            entry.exception()
        );
    }

    private String formatInstant(Instant instant) {
        return DateTimeFormatter.ISO_INSTANT.format(instant.atOffset(ZoneOffset.UTC));
    }

    private String formatAsText(List<LogEntryDto> logs) {
        StringBuilder sb = new StringBuilder();
        for (LogEntryDto log : logs) {
            sb.append(String.format("%s [%s] [%s] [%s] %s%n",
                log.timestamp(),
                log.level(),
                log.component(),
                log.thread(),
                log.message()));
            log.exception().ifPresent(ex -> sb.append("  ").append(ex).append(System.lineSeparator()));
        }
        return sb.toString();
    }

    private String formatAsJson(List<LogEntryDto> logs) {
        try {
            return objectMapper.writeValueAsString(logs);
        } catch (JsonProcessingException e) {
            LOGGER.error("Failed to serialize logs to JSON", e);
            return "[]";
        }
    }
}
