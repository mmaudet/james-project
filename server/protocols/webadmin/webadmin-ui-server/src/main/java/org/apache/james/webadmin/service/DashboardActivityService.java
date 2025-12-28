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
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import org.apache.james.webadmin.dto.ActivityStatsDto;
import org.apache.james.webadmin.dto.ErrorSummaryDto;
import org.apache.james.webadmin.dto.TopStatsDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Service for collecting and aggregating dashboard activity statistics.
 * <p>
 * Provides:
 * <ul>
 *   <li>Daily email sent/received/bounced counts</li>
 *   <li>Top senders and recipients</li>
 *   <li>Error category summaries</li>
 * </ul>
 * </p>
 * <p>
 * Note: This is a basic in-memory implementation. In production, this would integrate
 * with Dropwizard metrics, mail processing hooks, and persistent storage.
 * </p>
 */
@Singleton
public class DashboardActivityService {
    private static final Logger LOGGER = LoggerFactory.getLogger(DashboardActivityService.class);

    private static final int MAX_DAYS_HISTORY = 30;
    private static final int MAX_TOP_ENTRIES = 100;

    private final Map<LocalDate, DailyStats> dailyStats;
    private final Map<String, SenderStats> senderStats;
    private final Map<String, SenderStats> recipientStats;
    private final Map<String, ErrorStats> errorStats;

    @Inject
    public DashboardActivityService() {
        this.dailyStats = new ConcurrentHashMap<>();
        this.senderStats = new ConcurrentHashMap<>();
        this.recipientStats = new ConcurrentHashMap<>();
        this.errorStats = new ConcurrentHashMap<>();
    }

    /**
     * Records that an email was sent.
     *
     * @param sender the sender email address
     */
    public void recordEmailSent(String sender) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        getDailyStats(today).incrementSent();
        if (sender != null && !sender.isEmpty()) {
            getSenderStats(sender).record();
        }
    }

    /**
     * Records that an email was received.
     *
     * @param recipient the recipient email address
     */
    public void recordEmailReceived(String recipient) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        getDailyStats(today).incrementReceived();
        if (recipient != null && !recipient.isEmpty()) {
            getRecipientStats(recipient).record();
        }
    }

    /**
     * Records that an email bounced.
     */
    public void recordEmailBounced() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        getDailyStats(today).incrementBounced();
    }

    /**
     * Records an error occurrence.
     *
     * @param errorType the error category (e.g., "connection", "authentication", "delivery", "quota")
     */
    public void recordError(String errorType) {
        if (errorType == null || errorType.isEmpty()) {
            return;
        }
        getErrorStats(errorType).record();
    }

    /**
     * Gets activity statistics for the specified number of days.
     *
     * @param days number of days to include
     * @return activity statistics DTO
     */
    public ActivityStatsDto getActivityStats(int days) {
        int effectiveDays = Math.min(Math.max(days, 1), MAX_DAYS_HISTORY);
        LocalDate endDate = LocalDate.now(ZoneOffset.UTC);
        LocalDate startDate = endDate.minusDays(effectiveDays - 1);

        List<ActivityStatsDto.DailyStatsDto> dailyList = new ArrayList<>();
        long totalSent = 0;
        long totalReceived = 0;
        long totalBounced = 0;

        for (int i = 0; i < effectiveDays; i++) {
            LocalDate date = startDate.plusDays(i);
            DailyStats stats = dailyStats.getOrDefault(date, new DailyStats());

            long sent = stats.getSent();
            long received = stats.getReceived();
            long bounced = stats.getBounced();

            dailyList.add(new ActivityStatsDto.DailyStatsDto(
                date.toString(),
                sent,
                received,
                bounced
            ));

            totalSent += sent;
            totalReceived += received;
            totalBounced += bounced;
        }

        return new ActivityStatsDto(
            new ActivityStatsDto.PeriodDto(
                formatInstant(startDate.atStartOfDay().toInstant(ZoneOffset.UTC)),
                formatInstant(endDate.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC).minusMillis(1))
            ),
            dailyList,
            new ActivityStatsDto.TotalsDto(totalSent, totalReceived, totalBounced)
        );
    }

    /**
     * Gets top senders or recipients.
     *
     * @param type  "senders" or "recipients"
     * @param limit maximum number of entries
     * @return top statistics DTO
     */
    public TopStatsDto getTopStats(String type, int limit) {
        int effectiveLimit = Math.min(Math.max(limit, 1), MAX_TOP_ENTRIES);
        Map<String, SenderStats> statsMap = "recipients".equalsIgnoreCase(type) ? recipientStats : senderStats;
        String effectiveType = "recipients".equalsIgnoreCase(type) ? "recipients" : "senders";

        List<TopStatsDto.EntryDto> entries = statsMap.entrySet().stream()
            .sorted((a, b) -> Long.compare(b.getValue().getCount(), a.getValue().getCount()))
            .limit(effectiveLimit)
            .map(e -> new TopStatsDto.EntryDto(
                e.getKey(),
                e.getValue().getCount(),
                formatInstant(e.getValue().getLastActivity())
            ))
            .collect(Collectors.toList());

        return new TopStatsDto(effectiveType, entries);
    }

    /**
     * Gets error summary for the specified number of hours.
     *
     * @param hours number of hours to include
     * @return error summary DTO
     */
    public ErrorSummaryDto getErrorSummary(int hours) {
        int effectiveHours = Math.min(Math.max(hours, 1), 168); // Max 1 week
        Instant cutoff = Instant.now().minus(effectiveHours, ChronoUnit.HOURS);
        Instant now = Instant.now();

        List<ErrorSummaryDto.CategoryDto> categories = errorStats.entrySet().stream()
            .filter(e -> e.getValue().getLastOccurrence().isAfter(cutoff))
            .sorted((a, b) -> Long.compare(b.getValue().getCount(), a.getValue().getCount()))
            .map(e -> new ErrorSummaryDto.CategoryDto(
                e.getKey(),
                e.getValue().getCount(),
                formatInstant(e.getValue().getLastOccurrence())
            ))
            .collect(Collectors.toList());

        long total = categories.stream().mapToLong(ErrorSummaryDto.CategoryDto::count).sum();

        return new ErrorSummaryDto(
            new ErrorSummaryDto.PeriodDto(
                formatInstant(cutoff),
                formatInstant(now)
            ),
            categories,
            total
        );
    }

    /**
     * Clears all statistics. Primarily for testing.
     */
    public void clearStats() {
        dailyStats.clear();
        senderStats.clear();
        recipientStats.clear();
        errorStats.clear();
    }

    private DailyStats getDailyStats(LocalDate date) {
        cleanupOldStats();
        return dailyStats.computeIfAbsent(date, k -> new DailyStats());
    }

    private SenderStats getSenderStats(String address) {
        return senderStats.computeIfAbsent(address.toLowerCase(), k -> new SenderStats());
    }

    private SenderStats getRecipientStats(String address) {
        return recipientStats.computeIfAbsent(address.toLowerCase(), k -> new SenderStats());
    }

    private ErrorStats getErrorStats(String errorType) {
        return errorStats.computeIfAbsent(errorType.toLowerCase(), k -> new ErrorStats());
    }

    private void cleanupOldStats() {
        LocalDate cutoff = LocalDate.now(ZoneOffset.UTC).minusDays(MAX_DAYS_HISTORY);
        dailyStats.entrySet().removeIf(e -> e.getKey().isBefore(cutoff));
    }

    private String formatInstant(Instant instant) {
        return DateTimeFormatter.ISO_INSTANT.format(instant.atOffset(ZoneOffset.UTC));
    }

    /**
     * Internal class for daily email statistics.
     */
    private static class DailyStats {
        private final AtomicLong sent = new AtomicLong(0);
        private final AtomicLong received = new AtomicLong(0);
        private final AtomicLong bounced = new AtomicLong(0);

        void incrementSent() {
            sent.incrementAndGet();
        }

        void incrementReceived() {
            received.incrementAndGet();
        }

        void incrementBounced() {
            bounced.incrementAndGet();
        }

        long getSent() {
            return sent.get();
        }

        long getReceived() {
            return received.get();
        }

        long getBounced() {
            return bounced.get();
        }
    }

    /**
     * Internal class for tracking sender/recipient activity.
     */
    private static class SenderStats {
        private final AtomicLong count = new AtomicLong(0);
        private volatile Instant lastActivity = Instant.now();

        void record() {
            count.incrementAndGet();
            lastActivity = Instant.now();
        }

        long getCount() {
            return count.get();
        }

        Instant getLastActivity() {
            return lastActivity;
        }
    }

    /**
     * Internal class for tracking error statistics.
     */
    private static class ErrorStats {
        private final AtomicLong count = new AtomicLong(0);
        private volatile Instant lastOccurrence = Instant.now();

        void record() {
            count.incrementAndGet();
            lastOccurrence = Instant.now();
        }

        long getCount() {
            return count.get();
        }

        Instant getLastOccurrence() {
            return lastOccurrence;
        }
    }
}
