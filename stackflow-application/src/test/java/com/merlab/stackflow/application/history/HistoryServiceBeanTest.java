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
package com.merlab.stackflow.application.history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.history.EntityChangedEvent;
import com.merlab.stackflow.storage.dao.HistoryDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.History;
import com.merlab.stackflow.storage.entity.Users;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** {@link HistoryServiceBean} (C5.3) with mocked DAOs. */
class HistoryServiceBeanTest {

    private HistoryDao history;
    private UserDao users;
    private HistoryServiceBean service;

    @BeforeEach
    void setUp() {
        history = mock(HistoryDao.class);
        users = mock(UserDao.class);
        service = new HistoryServiceBean(history, users);
    }

    private History stored() {
        ArgumentCaptor<History> entry = ArgumentCaptor.forClass(History.class);
        verify(history).save(entry.capture());
        return entry.getValue();
    }

    @Test
    void anEventBecomesAnEntry() {
        Users grace = new Users(6L, "grace", "grace@merlab.local", "hash");
        when(users.findByUsername("grace")).thenReturn(grace);
        service.onChange(new EntityChangedEvent("grace", EntityChangedEvent.PROJECT, 4L, EntityChangedEvent.CREATE,
                "project Audio filters created"));
        History entry = stored();
        assertSame(grace, entry.getUser());
        assertEquals("grace", entry.getUsername());
        assertEquals("PROJECT", entry.getEntityType());
        assertEquals(4L, entry.getEntityId());
        assertEquals("CREATE", entry.getAction());
        assertEquals("project Audio filters created", entry.getDescription());
    }

    @Test
    void theNameIsKeptEvenWithoutTheUser() {
        service.onChange(new EntityChangedEvent("deleted", null, null, EntityChangedEvent.LOGIN, null));
        History entry = stored();
        assertNull(entry.getUser());
        assertEquals("deleted", entry.getUsername());
    }
}
