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

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

import org.apache.james.core.Username;

/**
 * In-memory implementation of OAuthProvisionedUserStore.
 * Suitable for development and testing, but data is lost on restart.
 * For production, consider implementing a persistent store (JPA, Cassandra, etc.).
 */
public class InMemoryOAuthProvisionedUserStore implements OAuthProvisionedUserStore {

    private final ConcurrentMap<Username, ProvisionedUserInfo> users;
    private final Clock clock;

    public InMemoryOAuthProvisionedUserStore() {
        this(Clock.systemUTC());
    }

    public InMemoryOAuthProvisionedUserStore(Clock clock) {
        this.users = new ConcurrentHashMap<>();
        this.clock = clock;
    }

    @Override
    public void recordProvisioning(Username username, String oauthSubject, String protocol) {
        Instant now = clock.instant();
        ProvisionedUserInfo info = new ProvisionedUserInfo(
            username,
            oauthSubject,
            now,
            protocol,
            Optional.of(now)
        );
        users.put(username, info);
    }

    @Override
    public void recordLogin(Username username, String oauthSubject, String protocol) {
        users.computeIfPresent(username, (key, existing) ->
            existing.withLastLogin(clock.instant()));
    }

    @Override
    public Optional<ProvisionedUserInfo> getInfo(Username username) {
        return Optional.ofNullable(users.get(username));
    }

    @Override
    public boolean isOAuthProvisioned(Username username) {
        return users.containsKey(username);
    }

    @Override
    public List<ProvisionedUserInfo> list(int offset, int limit) {
        return users.values().stream()
            .sorted(Comparator.comparing(ProvisionedUserInfo::provisionedAt).reversed())
            .skip(offset)
            .limit(limit)
            .collect(Collectors.toList());
    }

    @Override
    public long count() {
        return users.size();
    }
}
