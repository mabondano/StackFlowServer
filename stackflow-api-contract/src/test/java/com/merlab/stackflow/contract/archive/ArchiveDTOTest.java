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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.contract.pipeline.PipelineDTO;
import com.merlab.stackflow.contract.pipeline.PipelineStepDTO;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link ArchiveDTO} and {@link RollbackDTO}. */
class ArchiveDTOTest {

    private static final PipelineDTO PIPELINE = new PipelineDTO(4L, 3, true,
            List.of(PipelineStepDTO.of("LOAD", "signal:12"), PipelineStepDTO.of("RPN", "fft")), 1L,
            "2026-12-05T11:00:00Z");

    private static ArchiveDTO listed() {
        return new ArchiveDTO(40L, "PIPELINE", 9L, 3, "before update", null, 812L, 1L, "2026-12-05T12:00:00Z",
                "2027-06-05T12:00:00Z");
    }

    @Test
    void listItemReadsTheDocumentedJson() {
        String json = "{\"id\":40,\"entityType\":\"PIPELINE\",\"entityId\":9,\"version\":3,\"description\":\"before update\","
                + "\"sizeBytes\":812,\"createdBy\":1,\"createdAt\":\"2026-12-05T12:00:00Z\",\"expiresAt\":\"2027-06-05T12:00:00Z\"}";
        assertEquals(listed(), fromJson(json, ArchiveDTO.class));
        assertEquals(json, toJson(listed()));
        assertValid(listed());
    }

    @Test
    void contentIsTheArchivedEntityAsJson() {
        ArchiveDTO full = new ArchiveDTO(40L, "PIPELINE", 9L, 3, "before update", PIPELINE, 812L, 1L,
                "2026-12-05T12:00:00Z", null);
        ArchiveDTO read = fromJson(toJson(full), ArchiveDTO.class);
        // The client turns the content into the DTO named by entityType.
        assertEquals(PIPELINE, mapper().convertValue(read.content(), PipelineDTO.class));
        assertValid(read);
        assertNull(full.withoutContent().content());
        assertEquals(full.withoutContent(), roundTrip(full.withoutContent(), ArchiveDTO.class));
    }

    @Test
    void onlyPipelinesAndScenariosAreRestorable() {
        assertTrue(listed().restorable());
        assertTrue(new ArchiveDTO(41L, "SCENARIO", 5L, 1, null, null, 100L, null, "t", null).restorable());
        ArchiveDTO result = new ArchiveDTO(42L, "JOB_RESULT", 42L, 1, "job completed", null, 2_048L, null, "t", null);
        assertFalse(result.restorable());
        assertValid(result);
    }

    @Test
    void archiveFieldsAreChecked() {
        assertEquals(Set.of("id", "entityType", "entityId", "version", "description", "sizeBytes", "createdBy",
                "createdAt"), violatedFields(new ArchiveDTO(null, "USER", 0L, 0, "d".repeat(501), null, -1L, 0L, "",
                        null)));
    }

    @Test
    void rollbackRequestAndResponse() {
        assertEquals(RollbackDTO.request("bad cutoff"), fromJson("{\"reason\":\"bad cutoff\"}", RollbackDTO.class));
        assertValid(RollbackDTO.request(null));
        assertEquals("{}", toJson(RollbackDTO.request(null)));
        RollbackDTO response = new RollbackDTO("bad cutoff", 40L, "PIPELINE", 9L, 41L, 5, "2026-12-05T13:00:00Z");
        assertEquals("{\"reason\":\"bad cutoff\",\"archiveId\":40,\"entityType\":\"PIPELINE\",\"entityId\":9,"
                + "\"backupArchiveId\":41,\"newVersion\":5,\"rolledBackAt\":\"2026-12-05T13:00:00Z\"}", toJson(response));
        assertEquals(response, roundTrip(response, RollbackDTO.class));
        assertValid(response);
        RollbackDTO scenario = new RollbackDTO(null, 43L, "SCENARIO", 5L, 44L, null, "2026-12-05T13:00:00Z");
        assertEquals(scenario, roundTrip(scenario, RollbackDTO.class));
    }

    @Test
    void rollbackFieldsAreChecked() {
        assertEquals(Set.of("reason", "archiveId", "entityType", "entityId", "backupArchiveId", "newVersion"),
                violatedFields(new RollbackDTO("r".repeat(501), 0L, "JOB_RESULT", -1L, 0L, 0, null)));
    }
}
