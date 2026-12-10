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

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.history.EntityChangedEvent;
import com.merlab.stackflow.storage.dao.ApiKeyDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.ApiKeys;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

/** {@link ApiKeyService} (C3.5): stores only the SHA-256 hash of a secret ({@link ApiKeySecrets}). */
@ApplicationScoped
@Transactional
public class ApiKeyServiceBean implements ApiKeyService {

    /** Message of a 401 with an API key. */
    public static final String KEY_INVALID = "Invalid or expired API key";

    private final ApiKeyDao keys;
    private final UserDao users;
    private final Event<EntityChangedEvent> changes;
    private final Clock clock;

    @Inject
    public ApiKeyServiceBean(ApiKeyDao keys, UserDao users, Event<EntityChangedEvent> changes) {
        this(keys, users, changes, Clock.systemUTC());
    }

    ApiKeyServiceBean(ApiKeyDao keys, UserDao users, Event<EntityChangedEvent> changes, Clock clock) {
        this.keys = keys;
        this.users = users;
        this.changes = changes;
        this.clock = clock;
    }

    @Override
    public CreatedApiKey create(String username, String name, String expiresAt) {
        Users owner = user(username);
        Instant expiry = expiry(expiresAt);
        String secret = ApiKeySecrets.create();
        ApiKeys key = new ApiKeys(owner, name, ApiKeySecrets.prefix(secret), ApiKeySecrets.hash(secret), expiry);
        keys.save(key);
        changed(username, key, EntityChangedEvent.CREATE, "created");
        return new CreatedApiKey(key, secret);
    }

    @Override
    public List<ApiKeys> list(String username) {
        return keys.findByUser(user(username).getId());
    }

    @Override
    public void delete(String username, long id, boolean anyOwner) {
        ApiKeys key = keys.findById(id);
        if (key == null || !anyOwner && !key.getUser().getId().equals(user(username).getId())) {
            throw new NotFoundException("API key not found: " + id);
        }
        keys.delete(key);
        changed(username, key, EntityChangedEvent.DELETE, "deleted");
    }

    /** The prefix tells the keys apart; the secret never gets here. */
    private void changed(String by, ApiKeys key, String action, String what) {
        changes.fire(new EntityChangedEvent(by, EntityChangedEvent.API_KEY, key.getId(), action,
                "API key " + key.getName() + " (" + key.getPrefix() + ") of " + key.getUser().getUsername() + " " + what));
    }

    @Override
    public Optional<Users> authenticate(String secret) {
        if (secret == null || !secret.startsWith(ApiKeySecrets.START)) {
            return Optional.empty();
        }
        ApiKeys key = keys.findByKeyHash(ApiKeySecrets.hash(secret));
        Instant now = clock.instant();
        if (key == null || key.getExpiresAt() != null && !now.isBefore(key.getExpiresAt())) {
            return Optional.empty();
        }
        key.setLastUsedAt(now.truncatedTo(ChronoUnit.SECONDS));
        keys.update(key);
        return Optional.of(key.getUser());
    }

    private Users user(String username) {
        Users user = username == null ? null : users.findByUsername(username);
        if (user == null) {
            throw new UnauthorizedException(AuthServiceBean.TOKEN_INVALID);
        }
        return user;
    }

    /** The column has whole seconds, so the time is cut to seconds here and not silently by the database. */
    private Instant expiry(String text) {
        if (text == null) {
            return null;
        }
        Instant expiry;
        try {
            expiry = OffsetDateTime.parse(text).toInstant().truncatedTo(ChronoUnit.SECONDS);
        } catch (DateTimeException e) {
            throw invalidExpiry("must be an ISO-8601 time such as 2027-06-30T00:00:00Z");
        }
        if (!expiry.isAfter(clock.instant())) {
            throw invalidExpiry("must be in the future");
        }
        return expiry;
    }

    private static ValidationFailedException invalidExpiry(String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail("expiresAt", message)));
    }
}
