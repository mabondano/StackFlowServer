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
package com.merlab.stackflow.adapter.jakarta.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.merlab.stackflow.contract.admin.ConfigEntryDTO;
import com.merlab.stackflow.storage.entity.Config;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@link ConfigMapper} (C5.2). */
class ConfigMapperTest {

    @Test
    void anEntryBecomesItsDto() {
        Config entry = new Config("charts.max-points", "5000", null);
        entry.setUpdatedAt(Instant.parse("2026-12-10T12:00:00Z"));
        assertEquals(List.of(new ConfigEntryDTO("charts.max-points", "5000", "STRING", "2026-12-10T12:00:00Z")),
                ConfigMapper.toDTOs(List.of(entry)));
    }

    @Test
    void theValueOfASecretIsHidden() {
        assertEquals("***", ConfigMapper.toDTO(new Config("db.password", "v1-password", "STRING")).value());
        assertNull(ConfigMapper.toDTO(new Config("db.password", null, "STRING")).value());
    }
}
