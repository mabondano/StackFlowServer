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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.dao.UserSettingDao;
import com.merlab.stackflow.storage.entity.UserSettings;
import com.merlab.stackflow.storage.entity.Users;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** {@link UserSettingServiceBean} (C4.1) with mocked DAOs. */
class UserSettingServiceBeanTest {

    private final Users grace = new Users(6L, "grace", "grace.hopper@merlab.local", "hash");
    private final UserSettings theme = new UserSettings(grace, "ui.theme", "light", "STRING");
    private UserSettingDao settings;
    private UserSettingServiceBean service;

    @BeforeEach
    void setUp() {
        settings = mock(UserSettingDao.class);
        UserDao users = mock(UserDao.class);
        when(users.findByUsername("grace")).thenReturn(grace);
        when(settings.findByUser(6L)).thenReturn(List.of(theme));
        service = new UserSettingServiceBean(settings, users);
    }

    private static UserSettings change(String key, String value, String type) {
        return new UserSettings(null, key, value, type);
    }

    @Test
    void anExistingKeyIsReplacedAndANewOneCreated() {
        service.save("grace", List.of(change("ui.theme", "dark", null), change("charts.max-points", "5000", "NUMBER")));
        ArgumentCaptor<UserSettings> saved = ArgumentCaptor.forClass(UserSettings.class);
        verify(settings, times(2)).save(saved.capture());
        assertSame(theme, saved.getAllValues().get(0), "the stored row, not a second one");
        assertEquals("dark", theme.getValue());
        assertEquals("STRING", theme.getType(), "no type means STRING");
        UserSettings created = saved.getAllValues().get(1);
        assertSame(grace, created.getUser());
        assertEquals("charts.max-points", created.getKey());
        assertEquals("NUMBER", created.getType());
    }

    @Test
    void theLastOfTwoEqualKeysCounts() {
        service.save("grace", List.of(change("ui.theme", "dark", null), change("ui.theme", null, "JSON")));
        assertNull(theme.getValue());
        assertEquals("JSON", theme.getType());
    }

    @Test
    void aValueTooLongForTheColumnIs400AndNothingIsStored() {
        // two bytes per character in UTF-8
        String tooLong = "ñ".repeat(UserSettingServiceBean.MAX_VALUE_BYTES / 2 + 1);
        ValidationFailedException e = assertThrows(ValidationFailedException.class,
                () -> service.save("grace", List.of(change("ui.theme", "dark", null), change("notes", tooLong, null))));
        assertEquals("value", e.details().get(0).field());
        verify(settings, never()).save(any());
    }

    @Test
    void aUserWhoNoLongerExistsIs401() {
        assertEquals(List.of(theme), service.list("grace"));
        assertThrows(UnauthorizedException.class, () -> service.list("gone"));
        assertThrows(UnauthorizedException.class, () -> service.save(null, List.of()));
    }
}
