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
package com.merlab.stackflow.contract.admin;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.common.ValueTypes;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ConfigEntryDTOTest {

    private static ConfigEntryDTO modelForgeUrl() {
        return new ConfigEntryDTO("modelforge.url", "http://macmini:8080", ValueTypes.STRING, "2026-12-05T12:00:00Z");
    }

    @Test
    void roundTripKeepsAllFields() {
        assertEquals(modelForgeUrl(), roundTrip(modelForgeUrl(), ConfigEntryDTO.class));
    }

    @Test
    void readsTheDocumentedJsonShape() {
        String json = "{\"key\":\"modelforge.url\",\"value\":\"http://macmini:8080\",\"type\":\"STRING\","
                + "\"updatedAt\":\"2026-12-05T12:00:00Z\"}";
        assertEquals(modelForgeUrl(), fromJson(json, ConfigEntryDTO.class));
    }

    @Test
    void requestWithoutTypeOrTimestampIsValid() {
        assertValid(fromJson("{\"key\":\"jobs.workers\",\"value\":\"4\"}", ConfigEntryDTO.class));
        assertValid(modelForgeUrl());
    }

    @Test
    void keyIsRequiredRestrictedAndBounded() {
        assertEquals(Set.of("key"), violatedFields(new ConfigEntryDTO(null, "v", null, null)));
        assertEquals(Set.of("key"), violatedFields(new ConfigEntryDTO("jobs/workers", "v", null, null)));
        assertEquals(Set.of("key"), violatedFields(new ConfigEntryDTO("k".repeat(151), "v", null, null)));
        assertValid(new ConfigEntryDTO("k".repeat(150), null, null, null));
    }

    @Test
    void typeFollowsTheSharedValueTypes() {
        for (String type : ValueTypes.PATTERN.split("\\|")) {
            assertValid(new ConfigEntryDTO("k", "v", type, null));
        }
        assertEquals(Set.of("type"), violatedFields(new ConfigEntryDTO("k", "v", "INTEGER", null)));
    }
}
