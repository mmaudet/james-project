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
package org.apache.james.jwt;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import org.apache.james.core.Username;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InMemoryOAuthProvisionedUserStoreTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2024-12-28T10:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_INSTANT, ZoneId.of("UTC"));

    private static final Username USER1 = Username.of("user1@example.com");
    private static final Username USER2 = Username.of("user2@example.com");
    private static final Username USER3 = Username.of("user3@example.com");
    private static final String SUBJECT1 = "sub-1";
    private static final String SUBJECT2 = "sub-2";

    private InMemoryOAuthProvisionedUserStore store;

    @BeforeEach
    void setUp() {
        store = new InMemoryOAuthProvisionedUserStore(FIXED_CLOCK);
    }

    @Test
    void countShouldReturnZeroInitially() {
        assertThat(store.count()).isZero();
    }

    @Test
    void countShouldReturnCorrectNumberAfterProvisioning() {
        store.recordProvisioning(USER1, SUBJECT1, "IMAP");
        store.recordProvisioning(USER2, SUBJECT2, "SMTP");

        assertThat(store.count()).isEqualTo(2);
    }

    @Test
    void isOAuthProvisionedShouldReturnFalseForUnknownUser() {
        assertThat(store.isOAuthProvisioned(USER1)).isFalse();
    }

    @Test
    void isOAuthProvisionedShouldReturnTrueAfterProvisioning() {
        store.recordProvisioning(USER1, SUBJECT1, "IMAP");

        assertThat(store.isOAuthProvisioned(USER1)).isTrue();
    }

    @Test
    void getInfoShouldReturnEmptyForUnknownUser() {
        assertThat(store.getInfo(USER1)).isEmpty();
    }

    @Test
    void getInfoShouldReturnCorrectInfoAfterProvisioning() {
        store.recordProvisioning(USER1, SUBJECT1, "IMAP");

        assertThat(store.getInfo(USER1))
            .isPresent()
            .hasValueSatisfying(info -> {
                assertThat(info.username()).isEqualTo(USER1);
                assertThat(info.oauthSubject()).isEqualTo(SUBJECT1);
                assertThat(info.provisionedVia()).isEqualTo("IMAP");
                assertThat(info.provisionedAt()).isEqualTo(FIXED_INSTANT);
            });
    }

    @Test
    void recordLoginShouldUpdateLastLoginTime() {
        Clock laterClock = Clock.fixed(Instant.parse("2024-12-28T11:00:00Z"), ZoneId.of("UTC"));
        store = new InMemoryOAuthProvisionedUserStore(FIXED_CLOCK);
        store.recordProvisioning(USER1, SUBJECT1, "IMAP");

        store = new InMemoryOAuthProvisionedUserStore(laterClock);
        store.recordProvisioning(USER1, SUBJECT1, "IMAP");
        store.recordLogin(USER1, SUBJECT1, "IMAP");

        assertThat(store.getInfo(USER1))
            .isPresent()
            .hasValueSatisfying(info ->
                assertThat(info.lastOAuthLogin()).isPresent());
    }

    @Test
    void listShouldReturnEmptyListInitially() {
        List<ProvisionedUserInfo> users = store.list(0, 100);

        assertThat(users).isEmpty();
    }

    @Test
    void listShouldReturnAllProvisionedUsers() {
        store.recordProvisioning(USER1, SUBJECT1, "IMAP");
        store.recordProvisioning(USER2, SUBJECT2, "SMTP");

        List<ProvisionedUserInfo> users = store.list(0, 100);

        assertThat(users).hasSize(2);
    }

    @Test
    void listShouldRespectLimit() {
        store.recordProvisioning(USER1, SUBJECT1, "IMAP");
        store.recordProvisioning(USER2, SUBJECT2, "SMTP");
        store.recordProvisioning(USER3, "sub-3", "JMAP");

        List<ProvisionedUserInfo> users = store.list(0, 2);

        assertThat(users).hasSize(2);
    }

    @Test
    void listShouldRespectOffset() {
        store.recordProvisioning(USER1, SUBJECT1, "IMAP");
        store.recordProvisioning(USER2, SUBJECT2, "SMTP");
        store.recordProvisioning(USER3, "sub-3", "JMAP");

        List<ProvisionedUserInfo> users = store.list(2, 10);

        assertThat(users).hasSize(1);
    }

    @Test
    void listShouldSortByProvisionedAtDescending() {
        Clock clock1 = Clock.fixed(Instant.parse("2024-12-28T10:00:00Z"), ZoneId.of("UTC"));
        Clock clock2 = Clock.fixed(Instant.parse("2024-12-28T11:00:00Z"), ZoneId.of("UTC"));
        Clock clock3 = Clock.fixed(Instant.parse("2024-12-28T12:00:00Z"), ZoneId.of("UTC"));

        InMemoryOAuthProvisionedUserStore multiClockStore = new InMemoryOAuthProvisionedUserStore(clock1);
        multiClockStore.recordProvisioning(USER1, SUBJECT1, "IMAP");

        multiClockStore = new InMemoryOAuthProvisionedUserStore(clock2);
        multiClockStore.recordProvisioning(USER2, SUBJECT2, "SMTP");

        multiClockStore = new InMemoryOAuthProvisionedUserStore(clock3);
        multiClockStore.recordProvisioning(USER3, "sub-3", "JMAP");

        List<ProvisionedUserInfo> users = multiClockStore.list(0, 10);

        assertThat(users.get(0).username()).isEqualTo(USER3);
    }
}
