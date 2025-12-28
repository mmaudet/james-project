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

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO for activity statistics response.
 */
public record ActivityStatsDto(
    @JsonProperty("period") PeriodDto period,
    @JsonProperty("daily") List<DailyStatsDto> daily,
    @JsonProperty("totals") TotalsDto totals
) {
    /**
     * Time period for the statistics.
     */
    public record PeriodDto(
        @JsonProperty("start") String start,
        @JsonProperty("end") String end
    ) {}

    /**
     * Daily email statistics.
     */
    public record DailyStatsDto(
        @JsonProperty("date") String date,
        @JsonProperty("sent") long sent,
        @JsonProperty("received") long received,
        @JsonProperty("bounced") long bounced
    ) {}

    /**
     * Aggregated totals for the period.
     */
    public record TotalsDto(
        @JsonProperty("sent") long sent,
        @JsonProperty("received") long received,
        @JsonProperty("bounced") long bounced
    ) {}
}
