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

import java.util.Set;

import org.apache.james.acme.AcmeCertificateManager;
import org.apache.james.acme.AcmeConfiguration;
import org.apache.james.acme.TlsReloadListener;
import org.apache.james.json.DTOModule;
import org.apache.james.server.task.json.dto.TaskDTO;
import org.apache.james.server.task.json.dto.TaskDTOModule;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO for serializing/deserializing AcmeRenewalTask.
 */
public class AcmeRenewalTaskDTO implements TaskDTO {

    public static TaskDTOModule<AcmeRenewalTask, AcmeRenewalTaskDTO> module(
            AcmeCertificateManager certificateManager,
            AcmeConfiguration configuration,
            Set<TlsReloadListener> tlsReloadListeners) {
        return DTOModule
            .forDomainObject(AcmeRenewalTask.class)
            .convertToDTO(AcmeRenewalTaskDTO.class)
            .toDomainObjectConverter(dto -> dto.fromDTO(certificateManager, configuration, tlsReloadListeners))
            .toDTOConverter(AcmeRenewalTaskDTO::toDTO)
            .typeName(AcmeRenewalTask.TYPE.asString())
            .withFactory(TaskDTOModule::new);
    }

    public static AcmeRenewalTaskDTO toDTO(AcmeRenewalTask domainObject, String typeName) {
        return new AcmeRenewalTaskDTO(typeName, domainObject.getDomain());
    }

    private final String type;
    private final String domain;

    public AcmeRenewalTaskDTO(
            @JsonProperty("type") String type,
            @JsonProperty("domain") String domain) {
        this.type = type;
        this.domain = domain;
    }

    public AcmeRenewalTask fromDTO(
            AcmeCertificateManager certificateManager,
            AcmeConfiguration configuration,
            Set<TlsReloadListener> tlsReloadListeners) {
        return new AcmeRenewalTask(certificateManager, configuration, tlsReloadListeners);
    }

    @Override
    public String getType() {
        return type;
    }

    public String getDomain() {
        return domain;
    }
}
