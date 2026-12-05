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
package com.merlab.stackflow.contract.job;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.core.type.TypeReference;
import com.merlab.stackflow.contract.common.PageDTO;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class JobDTOTest {

    private static final TypeReference<PageDTO<JobDTO>> PAGE_OF_JOBS = new TypeReference<>() {
    };

    private static JobDTO running() {
        return new JobDTO("42", JobTypes.ML_ALGORITHM, JobStatuses.RUNNING, "2026-12-05T12:00:00Z",
                "2026-12-05T12:00:01Z", null, "c0ffee");
    }

    private static JobDTO completed() {
        return new JobDTO("41", JobTypes.RAG_QUERY, JobStatuses.COMPLETED, "2026-12-05T11:59:00Z",
                "2026-12-05T11:59:01Z", "2026-12-05T11:59:09Z", null);
    }

    @Test
    void readsTheDocumentedJsonShape() {
        String json = "{\"jobId\":\"42\",\"type\":\"ML_ALGORITHM\",\"status\":\"RUNNING\","
                + "\"createdAt\":\"2026-12-05T12:00:00Z\",\"startedAt\":\"2026-12-05T12:00:01Z\","
                + "\"correlationId\":\"c0ffee\"}";
        assertEquals(running(), fromJson(json, JobDTO.class));
        assertEquals(json, toJson(running()));
    }

    @Test
    void roundTripKeepsAllFields() {
        assertEquals(completed(), roundTrip(completed(), JobDTO.class));
    }

    @Test
    void pageOfJobsRoundTripsAndIsValid() {
        PageDTO<JobDTO> page = new PageDTO<>(List.of(running(), completed()), 2, 0, 50);
        assertEquals(page, roundTrip(page, PAGE_OF_JOBS));
        assertValid(page);
    }

    @Test
    void pendingJobNeedsOnlyIdTypeStatusAndCreation() {
        assertValid(new JobDTO("43", JobTypes.TEST_ECHO, JobStatuses.PENDING, "2026-12-05T12:01:00Z",
                null, null, null));
    }

    @Test
    void requiredFieldsAndKnownValuesAreChecked() {
        assertEquals(Set.of("jobId", "type", "status", "createdAt"),
                violatedFields(new JobDTO("", null, null, null, null, null, null)));
        assertEquals(Set.of("type", "status"),
                violatedFields(new JobDTO("1", "SCRIPT", "DONE", "2026-12-05T12:00:00Z", null, null, null)));
    }

    @Test
    void finishedFollowsTheFinalStates() {
        assertFalse(running().finished());
        assertTrue(completed().finished());
        for (String status : JobStatuses.ALL) {
            JobDTO job = new JobDTO("1", JobTypes.TEST_ECHO, status, "2026-12-05T12:00:00Z", null, null, null);
            assertEquals(JobStatuses.FINAL.contains(status), job.finished(), status);
            assertValid(job);
        }
    }

    @Test
    void statusPatternAndListsAgree() {
        assertEquals(new HashSet<>(JobStatuses.ALL), new HashSet<>(List.of(JobStatuses.PATTERN.split("\\|"))));
        assertEquals(List.of("COMPLETED", "FAILED", "CANCELLED"), JobStatuses.FINAL);
        assertTrue(JobStatuses.ALL.containsAll(JobStatuses.FINAL));
        assertFalse(JobStatuses.isFinal(null));
    }
}
