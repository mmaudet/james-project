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
package org.apache.james.webadmin.logging;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Instant;
import java.util.Optional;

import org.apache.james.webadmin.service.LogEntry;
import org.apache.james.webadmin.service.LogService;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.classic.spi.ThrowableProxy;
import ch.qos.logback.core.AppenderBase;

/**
 * Logback appender that captures log events and sends them to LogService.
 * <p>
 * This appender intercepts log events and stores them in the LogService ring buffer
 * for real-time viewing via the WebAdmin UI.
 * </p>
 * <p>
 * Configuration in logback.xml:
 * <pre>
 * &lt;appender name="WEBADMIN" class="org.apache.james.webadmin.logging.WebAdminLogAppender"/&gt;
 * &lt;root level="INFO"&gt;
 *   &lt;appender-ref ref="WEBADMIN"/&gt;
 * &lt;/root&gt;
 * </pre>
 * </p>
 */
public class WebAdminLogAppender extends AppenderBase<ILoggingEvent> {

    private static volatile LogService logService;

    /**
     * Sets the LogService instance to use for storing log entries.
     * Called during application startup to inject the service.
     *
     * @param service the LogService instance
     */
    public static void setLogService(LogService service) {
        logService = service;
    }

    /**
     * Clears the LogService reference.
     * Called during application shutdown.
     */
    public static void clearLogService() {
        logService = null;
    }

    @Override
    protected void append(ILoggingEvent event) {
        LogService service = logService;
        if (service == null) {
            return;
        }

        LogEntry entry = new LogEntry(
            Instant.ofEpochMilli(event.getTimeStamp()),
            event.getLevel().toString(),
            extractComponent(event.getLoggerName()),
            event.getThreadName(),
            event.getFormattedMessage(),
            formatException(event)
        );

        service.addLog(entry);
    }

    /**
     * Extracts a component identifier from the logger name.
     * Maps common James package patterns to component names.
     *
     * @param loggerName the fully qualified logger name
     * @return the component identifier
     */
    private String extractComponent(String loggerName) {
        if (loggerName == null) {
            return "core";
        }

        String lowerName = loggerName.toLowerCase();

        if (lowerName.contains(".smtp") || lowerName.contains("smtpserver")) {
            return "smtp";
        }
        if (lowerName.contains(".imap") || lowerName.contains("imapserver")) {
            return "imap";
        }
        if (lowerName.contains(".pop3") || lowerName.contains("pop3server")) {
            return "pop3";
        }
        if (lowerName.contains(".jmap")) {
            return "jmap";
        }
        if (lowerName.contains(".acme")) {
            return "acme";
        }
        if (lowerName.contains(".oauth") || lowerName.contains(".jwt") || lowerName.contains(".oidc")) {
            return "oauth";
        }
        if (lowerName.contains(".queue") || lowerName.contains("mailqueue")) {
            return "queue";
        }
        if (lowerName.contains(".mailet") || lowerName.contains("camel")) {
            return "mailet";
        }
        if (lowerName.contains(".mailbox")) {
            return "mailbox";
        }
        if (lowerName.contains(".webadmin")) {
            return "webadmin";
        }
        if (lowerName.contains(".task")) {
            return "task";
        }

        return "core";
    }

    /**
     * Formats the exception from a logging event as a string.
     *
     * @param event the logging event
     * @return the formatted exception, or empty if no exception
     */
    private Optional<String> formatException(ILoggingEvent event) {
        IThrowableProxy throwableProxy = event.getThrowableProxy();
        if (throwableProxy == null) {
            return Optional.empty();
        }

        if (throwableProxy instanceof ThrowableProxy) {
            Throwable throwable = ((ThrowableProxy) throwableProxy).getThrowable();
            if (throwable != null) {
                StringWriter sw = new StringWriter();
                PrintWriter pw = new PrintWriter(sw);
                throwable.printStackTrace(pw);
                return Optional.of(sw.toString());
            }
        }

        return Optional.of(formatThrowableProxy(throwableProxy));
    }

    /**
     * Formats a throwable proxy when the actual throwable is not available.
     */
    private String formatThrowableProxy(IThrowableProxy proxy) {
        StringBuilder sb = new StringBuilder();
        sb.append(proxy.getClassName())
          .append(": ")
          .append(proxy.getMessage());

        if (proxy.getStackTraceElementProxyArray() != null) {
            for (var element : proxy.getStackTraceElementProxyArray()) {
                sb.append(System.lineSeparator())
                  .append("\tat ")
                  .append(element.getSTEAsString());
            }
        }

        return sb.toString();
    }
}
