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
package com.merlab.stackflow.application.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.storage.dao.ConfigDao;
import com.merlab.stackflow.storage.entity.Config;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link ConfigServiceBean} (C5.1) with a mocked environment and table. */
class ConfigServiceBeanTest {

    private static final String KEY = ConfigKeys.CORS_ORIGINS;
    private static final String DEFAULT = "http://localhost:5173";

    private org.eclipse.microprofile.config.Config environment;
    private ConfigDao dao;
    private ConfigServiceBean config;

    @BeforeEach
    void setUp() {
        environment = mock(org.eclipse.microprofile.config.Config.class);
        when(environment.getOptionalValue(any(), eq(String.class))).thenReturn(Optional.empty());
        dao = mock(ConfigDao.class);
        config = new ConfigServiceBean(environment, dao);
    }

    private void table(String key, String value) {
        when(dao.findAll()).thenReturn(List.of(new Config(key, value, "STRING")));
        config.reload();
    }

    @Test
    void environmentThenTableThenDefault() {
        assertEquals(DEFAULT, config.get(KEY));
        table(KEY, "https://table.merlab.local");
        assertEquals("https://table.merlab.local", config.get(KEY));
        when(environment.getOptionalValue(KEY, String.class)).thenReturn(Optional.of("https://env.merlab.local"));
        assertEquals("https://env.merlab.local", config.get(KEY));
    }

    @Test
    void anEmptyValueCountsAsMissing() {
        when(environment.getOptionalValue(KEY, String.class)).thenReturn(Optional.of(" "));
        table(KEY, "");
        assertEquals(DEFAULT, config.get(KEY));
        table(KEY, null);
        assertEquals(DEFAULT, config.get(KEY));
    }

    @Test
    void aMissingKeyIsNamed() {
        assertTrue(config.find("stackflow.unknown").isEmpty());
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> config.get("stackflow.unknown"));
        assertEquals("Missing configuration: stackflow.unknown", e.getMessage());
    }

    @Test
    void theTableIsReadOnceUntilReload() {
        config.get(KEY);
        config.get(KEY);
        verify(dao, times(1)).findAll();
        when(dao.findAll()).thenReturn(List.of(new Config(KEY, "https://new.merlab.local", null)));
        assertEquals(DEFAULT, config.get(KEY), "still the old table");
        config.reload();
        assertEquals("https://new.merlab.local", config.get(KEY));
    }
}
