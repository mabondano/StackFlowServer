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
package com.merlab.stackflow.contract.archive;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.mapper;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.JsonNode;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.scenario.ScenarioDTO;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** {@link ArchiveDTO}, {@link RollbackDTO} and {@link ArchiveExamples}. */
class ArchiveDTOTest {

    @Test
    void theExamplesAreRight() throws Exception {
        JsonNode items = mapper().readTree(ArchiveExamples.PAGE).get("items");
        for (JsonNode item : items) {
            assertValid(fromJson(item.toString(), ArchiveDTO.class));
        }
        ArchiveDTO archive = fromJson(ArchiveExamples.ARCHIVE, ArchiveDTO.class);
        assertValid(archive);
        // the content is a request body again
        ScenarioDTO scenario = mapper().convertValue(archive.content(), ScenarioDTO.class);
        assertValid(scenario);
        assertEquals(Map.of("window", 20), scenario.config());
        assertEquals(archive, roundTrip(archive, ArchiveDTO.class));
        assertEquals(RollbackDTO.request("bad window"), fromJson(ArchiveExamples.ROLLBACK, RollbackDTO.class));
        assertValid(fromJson(ArchiveExamples.ROLLED_BACK, RollbackDTO.class));
        for (String error : List.of(ArchiveExamples.ERROR_FILTER, ArchiveExamples.ERROR_GONE,
                ArchiveExamples.ERROR_FORBIDDEN, ArchiveExamples.ERROR_NOT_FOUND)) {
            assertValid(fromJson(error, ErrorDTO.class));
        }
    }

    @Test
    void theFieldsAreChecked() {
        assertEquals(Set.of("id", "entityType", "entityId", "version", "description", "sizeBytes", "createdBy",
                "createdAt"), violatedFields(new ArchiveDTO(null, "PIPELINE", 0L, 0, "d".repeat(501), null, -1L, 0L, "")));
        assertEquals(Set.of("reason", "archiveId", "entityType", "entityId", "backupArchiveId"),
                violatedFields(new RollbackDTO("r".repeat(401), 0L, "JOB_RESULT", -1L, 0L, null)));
        assertValid(RollbackDTO.request(null));
        assertEquals("{}", toJson(RollbackDTO.request(null)));
    }
}
