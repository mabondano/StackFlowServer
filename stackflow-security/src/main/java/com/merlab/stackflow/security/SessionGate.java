/*
 * Copyright 2026 Merly Abondano
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.merlab.stackflow.security;

import com.merlab.stackflow.storage.dao.UserDao;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.TransactionPhase;
import jakarta.inject.Inject;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Knows whose tokens are no longer valid since the password changed (FS6). In memory, because the login check runs for
 * every request, on threads that must not wait for the database. A change on this server counts at once; one on another
 * server with the same database after the next {@link #reload()}.
 */
@ApplicationScoped
public class SessionGate {

    private final UserDao users;
    private final Map<String, Long> sessionsFrom = new ConcurrentHashMap<>();

    @Inject
    public SessionGate(UserDao users) {
        this.users = users;
    }

    /** Reads the database again. */
    public void reload() {
        users.sessionsFrom().forEach((username, from) -> sessionsFrom.merge(username, from, Math::max));
    }

    void onChange(@Observes(during = TransactionPhase.AFTER_SUCCESS) SessionsEnded change) {
        sessionsFrom.merge(change.username(), change.sessionsFrom(), Math::max);
    }

    boolean isOpen(TokenClaims token) {
        return token.session().sessionsFrom() >= sessionsFrom.getOrDefault(token.username(), 0L);
    }
}
