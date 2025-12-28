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
import java.util.Optional;

import org.apache.james.json.DTOModule;
import org.apache.james.server.task.json.dto.AdditionalInformationDTO;
import org.apache.james.server.task.json.dto.AdditionalInformationDTOModule;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO for serializing/deserializing AcmeRenewalTask.AdditionalInformation.
 */
public class AcmeRenewalTaskAdditionalInformationDTO implements AdditionalInformationDTO {

    public static AdditionalInformationDTOModule<AcmeRenewalTask.AdditionalInformation, AcmeRenewalTaskAdditionalInformationDTO> module() {
        return DTOModule.forDomainObject(AcmeRenewalTask.AdditionalInformation.class)
            .convertToDTO(AcmeRenewalTaskAdditionalInformationDTO.class)
            .toDomainObjectConverter(dto -> new AcmeRenewalTask.AdditionalInformation(
                dto.timestamp,
                dto.domain,
                dto.status,
                dto.newExpiryDate))
            .toDTOConverter((details, type) -> new AcmeRenewalTaskAdditionalInformationDTO(
                type,
                details.getDomain(),
                details.getStatus(),
                details.getNewExpiryDate(),
                details.timestamp()))
            .typeName(AcmeRenewalTask.TYPE.asString())
            .withFactory(AdditionalInformationDTOModule::new);
    }

    private final String type;
    private final String domain;
    private final String status;
    private final Optional<Instant> newExpiryDate;
    private final Instant timestamp;

    public AcmeRenewalTaskAdditionalInformationDTO(
            @JsonProperty("type") String type,
            @JsonProperty("domain") String domain,
            @JsonProperty("status") String status,
            @JsonProperty("newExpiryDate") Optional<Instant> newExpiryDate,
            @JsonProperty("timestamp") Instant timestamp) {
        this.type = type;
        this.domain = domain;
        this.status = status;
        this.newExpiryDate = newExpiryDate;
        this.timestamp = timestamp;
    }

    @Override
    public String getType() {
        return type;
    }

    public String getDomain() {
        return domain;
    }

    public String getStatus() {
        return status;
    }

    public Optional<Instant> getNewExpiryDate() {
        return newExpiryDate;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}
