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

import com.fasterxml.jackson.core.type.TypeReference;
import com.merlab.stackflow.contract.common.PageDTO;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class HistoryDTOTest {

    private static HistoryDTO pipelineUpdate() {
        return new HistoryDTO(120, 1L, "merly", "PIPELINE", 9L, "UPDATE", "version 3 is now current",
                "2026-12-05T12:00:00Z");
    }

    @Test
    void roundTripKeepsAllFields() {
        assertEquals(pipelineUpdate(), roundTrip(pipelineUpdate(), HistoryDTO.class));
    }

    @Test
    void readsTheDocumentedJsonShape() {
        String json = "{\"id\":120,\"userId\":1,\"username\":\"merly\",\"entityType\":\"PIPELINE\",\"entityId\":9,"
                + "\"action\":\"UPDATE\",\"description\":\"version 3 is now current\",\"date\":\"2026-12-05T12:00:00Z\"}";
        assertEquals(pipelineUpdate(), fromJson(json, HistoryDTO.class));
    }

    @Test
    void entryWithoutEntityIsValid() {
        assertValid(new HistoryDTO(121, 1L, null, null, null, "LOGIN", null, "2026-12-05T12:01:00Z"));
    }

    /** C5.3: the entry stays when its user is deleted. */
    @Test
    void entryOfADeletedUserIsValid() {
        assertValid(new HistoryDTO(122, null, "grace", "PROJECT", 4L, "DELETE", null, "2026-12-10T12:00:00Z"));
    }

    @Test
    void requiredFieldsAndLimitsAreChecked() {
        assertValid(pipelineUpdate());
        assertEquals(Set.of("id", "userId", "entityId", "action", "date"),
                violatedFields(new HistoryDTO(0, 0L, null, null, 0L, "", null, null)));
        assertEquals(Set.of("entityType", "action"),
                violatedFields(new HistoryDTO(1, 1L, null, "e".repeat(101), null, "a".repeat(51), null, "x")));
    }

    @Test
    void travelsInsideAPage() {
        PageDTO<HistoryDTO> page = new PageDTO<>(List.of(pipelineUpdate()), 1, 0, 50);
        assertEquals(page, roundTrip(page, new TypeReference<PageDTO<HistoryDTO>>() {
        }));
        assertValid(page);
    }
}
