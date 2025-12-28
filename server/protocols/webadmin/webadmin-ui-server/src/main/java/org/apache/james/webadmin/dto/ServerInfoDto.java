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

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO for server information response.
 * <p>
 * Contains James version, JVM info, OS info, and memory statistics.
 * </p>
 */
public record ServerInfoDto(
    @JsonProperty("version") String version,
    @JsonProperty("javaVersion") String javaVersion,
    @JsonProperty("hostname") String hostname,
    @JsonProperty("startTime") String startTime,
    @JsonProperty("uptime") long uptime,
    @JsonProperty("os") OsInfoDto os,
    @JsonProperty("memory") MemoryInfoDto memory
) {
    /**
     * Operating system information.
     */
    public record OsInfoDto(
        @JsonProperty("name") String name,
        @JsonProperty("version") String version,
        @JsonProperty("arch") String arch
    ) {}

    /**
     * Memory usage information in bytes.
     */
    public record MemoryInfoDto(
        @JsonProperty("heapUsed") long heapUsed,
        @JsonProperty("heapMax") long heapMax,
        @JsonProperty("nonHeapUsed") long nonHeapUsed
    ) {}
}
