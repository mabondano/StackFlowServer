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
package com.merlab.stackflow.adapter.jakarta.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.merlab.stackflow.contract.user.UserSettingDTO;
import com.merlab.stackflow.storage.entity.UserSettings;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@link UserSettingMapper} (C4.1). */
class UserSettingMapperTest {

    @Test
    void aStoredSettingBecomesItsDto() {
        UserSettings setting = new UserSettings(null, "ui.theme", "dark", null);
        setting.setUpdatedAt(Instant.parse("2026-12-10T12:00:00Z"));
        assertEquals(List.of(new UserSettingDTO("ui.theme", "dark", "STRING", "2026-12-10T12:00:00Z")),
                UserSettingMapper.toDTOs(List.of(setting)));
    }

    @Test
    void theTimeOfARequestIsIgnored() {
        UserSettings setting = UserSettingMapper.toEntities(
                List.of(new UserSettingDTO("charts.max-points", "5000", "NUMBER", "1999-01-01T00:00:00Z"))).get(0);
        assertEquals("charts.max-points", setting.getKey());
        assertEquals("5000", setting.getValue());
        assertEquals("NUMBER", setting.getType());
        assertNull(setting.getUpdatedAt());
    }
}
