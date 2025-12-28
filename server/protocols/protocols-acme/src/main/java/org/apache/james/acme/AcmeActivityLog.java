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

import java.time.Instant;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * Ring buffer for ACME activity logs.
 * <p>
 * This class maintains a bounded queue of log entries for ACME operations,
 * providing recent activity history that can be exposed via the WebAdmin API.
 * </p>
 * <p>
 * The implementation is thread-safe and automatically evicts oldest entries
 * when the maximum capacity is reached.
 * </p>
 */
public class AcmeActivityLog {

    /**
     * Log level for ACME activity entries.
     */
    public enum Level {
        DEBUG,
        INFO,
        WARN,
        ERROR
    }

    /**
     * Immutable record representing a single log entry.
     *
     * @param timestamp when the log entry was created
     * @param level the severity level of the log entry
     * @param message the log message
     */
    public record LogEntry(Instant timestamp, Level level, String message) {
    }

    private static final int DEFAULT_MAX_ENTRIES = 500;

    private final ConcurrentLinkedDeque<LogEntry> entries;
    private final int maxEntries;

    /**
     * Creates a new activity log with the default maximum capacity of 500 entries.
     */
    public AcmeActivityLog() {
        this(DEFAULT_MAX_ENTRIES);
    }

    /**
     * Creates a new activity log with the specified maximum capacity.
     *
     * @param maxEntries maximum number of entries to retain
     */
    public AcmeActivityLog(int maxEntries) {
        this.entries = new ConcurrentLinkedDeque<>();
        this.maxEntries = maxEntries;
    }

    /**
     * Add a log entry with the specified level and message.
     *
     * @param level the log level
     * @param message the log message
     */
    public void log(Level level, String message) {
        entries.addFirst(new LogEntry(Instant.now(), level, message));
        trimToSize();
    }

    /**
     * Add a DEBUG level log entry.
     *
     * @param message the log message
     */
    public void debug(String message) {
        log(Level.DEBUG, message);
    }

    /**
     * Add an INFO level log entry.
     *
     * @param message the log message
     */
    public void info(String message) {
        log(Level.INFO, message);
    }

    /**
     * Add a WARN level log entry.
     *
     * @param message the log message
     */
    public void warn(String message) {
        log(Level.WARN, message);
    }

    /**
     * Add an ERROR level log entry.
     *
     * @param message the log message
     */
    public void error(String message) {
        log(Level.ERROR, message);
    }

    /**
     * Get the most recent log entries.
     *
     * @param limit maximum number of entries to return
     * @return list of log entries, most recent first
     */
    public List<LogEntry> getRecentLogs(int limit) {
        return entries.stream()
            .limit(Math.min(limit, maxEntries))
            .toList();
    }

    /**
     * Get all log entries.
     *
     * @return list of all log entries, most recent first
     */
    public List<LogEntry> getAllLogs() {
        return List.copyOf(entries);
    }

    /**
     * Get the current number of log entries.
     *
     * @return count of entries
     */
    public int size() {
        return entries.size();
    }

    /**
     * Clear all log entries.
     */
    public void clear() {
        entries.clear();
    }

    private void trimToSize() {
        while (entries.size() > maxEntries) {
            entries.removeLast();
        }
    }
}
