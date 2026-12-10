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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.history.EntityChangedEvent;
import com.merlab.stackflow.storage.dao.ApiKeyDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.ApiKeys;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.event.Event;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link ApiKeyServiceBean} (C3.5) with mocked DAOs and a fixed clock. */
class ApiKeyServiceBeanTest {

    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00.5Z");

    private final Users grace = new Users(6L, "grace", "grace.hopper@merlab.local", "hash");
    private final Users ada = new Users(7L, "ada", "ada@merlab.local", "hash");
    private ApiKeyDao keys;
    private Event<EntityChangedEvent> changes;
    private ApiKeyServiceBean service;

    @BeforeEach
    void setUp() {
        keys = mock(ApiKeyDao.class);
        UserDao users = mock(UserDao.class);
        when(users.findByUsername("grace")).thenReturn(grace);
        when(users.findByUsername("ada")).thenReturn(ada);
        changes = mock();
        service = new ApiKeyServiceBean(keys, users, changes, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void onlyTheHashOfTheSecretIsStored() {
        CreatedApiKey created = service.create("grace", "trading-bot", "2027-06-30T02:00:00.9+02:00");
        ApiKeys key = created.key();
        verify(keys).save(key);
        verify(changes).fire(new EntityChangedEvent("grace", "API_KEY", null, "CREATE",
                "API key trading-bot (" + key.getPrefix() + ") of grace created"));
        assertSame(grace, key.getUser());
        assertEquals("trading-bot", key.getName());
        assertEquals(ApiKeySecrets.hash(created.secret()), key.getKeyHash());
        assertTrue(created.secret().startsWith(key.getPrefix()));
        assertEquals(Instant.parse("2027-06-30T00:00:00Z"), key.getExpiresAt(), "UTC, whole seconds");
        assertFalse(created.toString().contains(created.secret()), "toString hides the secret");
        assertFalse(key.toString().contains(key.getKeyHash()), "toString hides the hash");
        assertNull(service.create("grace", "no-expiry", null).key().getExpiresAt());
    }

    @Test
    void aWrongOrPastExpiryIs400WithItsField() {
        for (String expiry : new String[] {"tomorrow", "2027-06-30", "", "2026-12-10T11:59:59Z"}) {
            ValidationFailedException e = assertThrows(ValidationFailedException.class,
                    () -> service.create("grace", "trading-bot", expiry), expiry);
            assertEquals("expiresAt", e.details().get(0).field());
        }
        verify(keys, never()).save(any());
    }

    @Test
    void aValidKeyGivesItsOwnerAndNotesTheUse() {
        CreatedApiKey created = service.create("grace", "trading-bot", null);
        when(keys.findByKeyHash(created.key().getKeyHash())).thenReturn(created.key());
        assertSame(grace, service.authenticate(created.secret()).orElseThrow());
        assertEquals(Instant.parse("2026-12-10T12:00:00Z"), created.key().getLastUsedAt());
        verify(keys).update(created.key());
    }

    @Test
    void anUnknownExpiredOrMissingKeyGivesNobody() {
        CreatedApiKey created = service.create("grace", "trading-bot", "2027-06-30T00:00:00Z");
        created.key().setExpiresAt(NOW);
        when(keys.findByKeyHash(created.key().getKeyHash())).thenReturn(created.key());
        assertTrue(service.authenticate(created.secret()).isEmpty(), "expired");
        assertTrue(service.authenticate(ApiKeySecrets.create()).isEmpty(), "unknown");
        assertTrue(service.authenticate(null).isEmpty());
        assertTrue(service.authenticate("something else").isEmpty());
        verify(keys, never()).update(any());
    }

    @Test
    void everyoneDeletesOwnKeysAndAnAdministratorAll() {
        ApiKeys key = service.create("grace", "trading-bot", null).key();
        when(keys.findById(1L)).thenReturn(key);
        assertThrows(NotFoundException.class, () -> service.delete("ada", 1, false), "the key of someone else");
        assertThrows(NotFoundException.class, () -> service.delete("ada", 2, true), "no such key");
        verify(keys, never()).delete(any());
        service.delete("grace", 1, false);
        service.delete("ada", 1, true);
        verify(keys, org.mockito.Mockito.times(2)).delete(key);
    }

    @Test
    void aUserWhoNoLongerExistsIs401() {
        assertThrows(UnauthorizedException.class, () -> service.list("gone"));
        assertThrows(UnauthorizedException.class, () -> service.create(null, "trading-bot", null));
    }
}
