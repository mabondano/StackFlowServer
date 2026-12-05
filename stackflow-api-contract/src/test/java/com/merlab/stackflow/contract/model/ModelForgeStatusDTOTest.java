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
package com.merlab.stackflow.contract.model;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link ModelForgeStatusDTO}. */
class ModelForgeStatusDTOTest {

    @Test
    void readsTheDocumentedJson() {
        ModelForgeStatusDTO up = new ModelForgeStatusDTO(true, true, "0.3.1", 2, null, "2026-12-05T12:00:00Z");
        String json = "{\"installed\":true,\"reachable\":true,\"version\":\"0.3.1\",\"queue\":2,"
                + "\"checkedAt\":\"2026-12-05T12:00:00Z\"}";
        assertEquals(up, fromJson(json, ModelForgeStatusDTO.class));
        assertEquals(json, toJson(up));
        assertValid(up);
        assertTrue(up.usable());
    }

    @Test
    void notInstalledAndUnreachable() {
        ModelForgeStatusDTO missing = ModelForgeStatusDTO.notInstalled("2026-12-05T12:00:00Z");
        assertEquals("{\"installed\":false,\"reachable\":false,\"message\":\"ModelForge adapter not installed\","
                + "\"checkedAt\":\"2026-12-05T12:00:00Z\"}", toJson(missing));
        assertEquals(missing, roundTrip(missing, ModelForgeStatusDTO.class));
        assertValid(missing);
        assertFalse(missing.usable());
        ModelForgeStatusDTO down = new ModelForgeStatusDTO(true, false, null, null, "connect timed out after 3000 ms",
                "2026-12-05T12:00:00Z");
        assertEquals(down, roundTrip(down, ModelForgeStatusDTO.class));
        assertValid(down);
        assertFalse(down.usable());
    }

    @Test
    void fieldsAreChecked() {
        assertEquals(Set.of("version", "queue", "message", "checkedAt"), violatedFields(new ModelForgeStatusDTO(true,
                true, "v".repeat(51), -1, "m".repeat(501), "")));
    }
}
