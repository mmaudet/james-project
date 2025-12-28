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

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AcmeExceptionTest {

    @Test
    void acmeExceptionShouldContainMessage() {
        AcmeException exception = new AcmeException("Test error");
        assertThat(exception.getMessage()).isEqualTo("Test error");
        assertThat(exception.getCause()).isNull();
    }

    @Test
    void acmeExceptionShouldContainMessageAndCause() {
        Throwable cause = new RuntimeException("Root cause");
        AcmeException exception = new AcmeException("Test error", cause);
        assertThat(exception.getMessage()).isEqualTo("Test error");
        assertThat(exception.getCause()).isEqualTo(cause);
    }

    @Test
    void configurationExceptionShouldExtendAcmeException() {
        AcmeConfigurationException exception = new AcmeConfigurationException("Config error");
        assertThat(exception).isInstanceOf(AcmeException.class);
        assertThat(exception.getMessage()).isEqualTo("Config error");
    }

    @Test
    void configurationExceptionShouldContainCause() {
        Throwable cause = new RuntimeException("Parse error");
        AcmeConfigurationException exception = new AcmeConfigurationException("Config error", cause);
        assertThat(exception.getCause()).isEqualTo(cause);
    }

    @Test
    void challengeExceptionShouldExtendAcmeException() {
        AcmeChallengeException exception = new AcmeChallengeException("Challenge failed");
        assertThat(exception).isInstanceOf(AcmeException.class);
        assertThat(exception.getMessage()).isEqualTo("Challenge failed");
    }

    @Test
    void challengeExceptionShouldContainCause() {
        Throwable cause = new RuntimeException("HTTP error");
        AcmeChallengeException exception = new AcmeChallengeException("Challenge failed", cause);
        assertThat(exception.getCause()).isEqualTo(cause);
    }

    @Test
    void certificateExceptionShouldExtendAcmeException() {
        AcmeCertificateException exception = new AcmeCertificateException("Certificate error");
        assertThat(exception).isInstanceOf(AcmeException.class);
        assertThat(exception.getMessage()).isEqualTo("Certificate error");
    }

    @Test
    void certificateExceptionShouldContainCause() {
        Throwable cause = new RuntimeException("Storage error");
        AcmeCertificateException exception = new AcmeCertificateException("Certificate error", cause);
        assertThat(exception.getCause()).isEqualTo(cause);
    }
}
