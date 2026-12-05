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
import static com.merlab.stackflow.contract.support.JsonTestSupport.mapper;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.contract.common.ErrorDTO;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class JobResultDTOTest {

    /** Stand-in for a typed result DTO such as {@code MlRunResponse} (step A4). */
    record SampleMlRun(boolean success, String consoleOutput, Map<String, Double> metrics) {
    }

    private static final String DONE = "2026-12-05T12:00:03Z";

    private static JobResultDTO echo() {
        return new JobResultDTO("42", JobTypes.TEST_ECHO, JobStatuses.COMPLETED, Map.of("echo", "hi"), null, DONE);
    }

    @Test
    void readsTheDocumentedJsonShape() {
        String json = "{\"jobId\":\"42\",\"type\":\"TEST_ECHO\",\"status\":\"COMPLETED\",\"result\":{\"echo\":\"hi\"},"
                + "\"completedAt\":\"2026-12-05T12:00:03Z\"}";
        assertEquals(echo(), fromJson(json, JobResultDTO.class));
        assertEquals(json, toJson(echo()));
    }

    @Test
    void typedResultIsWrittenByItsRuntimeClassAndReadBackByType() {
        SampleMlRun run = new SampleMlRun(true, "k=3 converged", Map.of("inertia", 12.5));
        JobResultDTO written = new JobResultDTO("7", JobTypes.ML_ALGORITHM, JobStatuses.COMPLETED, run, null, DONE);

        String json = toJson(written);
        assertTrue(json.contains("\"result\":{\"success\":true,\"consoleOutput\":\"k=3 converged\""));

        JobResultDTO read = fromJson(json, JobResultDTO.class);
        assertEquals(JobTypes.ML_ALGORITHM, read.type());
        assertEquals(run, mapper().convertValue(read.result(), SampleMlRun.class));
    }

    @Test
    void resultMayBeAListOrAScalar() {
        JobResultDTO list = new JobResultDTO("8", JobTypes.ML_PREDICT, JobStatuses.COMPLETED, List.of(0.1, 0.9), null, DONE);
        JobResultDTO scalar = new JobResultDTO("9", JobTypes.ML_PREDICT, JobStatuses.COMPLETED, 0.75, null, DONE);
        assertEquals(list, roundTrip(list, JobResultDTO.class));
        assertEquals(scalar, roundTrip(scalar, JobResultDTO.class));
    }

    @Test
    void failedJobCarriesAValidatedError() {
        ErrorDTO timeout = new ErrorDTO("UPSTREAM_TIMEOUT", 504, "ModelForge did not answer in 300 s", "c0ffee", null);
        JobResultDTO failed = new JobResultDTO("10", JobTypes.MODELFORGE_TRAIN, JobStatuses.FAILED, null, timeout, DONE);
        assertEquals(failed, roundTrip(failed, JobResultDTO.class));
        assertValid(failed);
        assertFalse(failed.succeeded());

        JobResultDTO broken = new JobResultDTO("10", JobTypes.MODELFORGE_TRAIN, JobStatuses.FAILED, null,
                new ErrorDTO("", 504, "m", null, null), DONE);
        assertEquals(Set.of("error.code"), violatedFields(broken));
    }

    @Test
    void cancelledJobHasNeitherResultNorError() {
        JobResultDTO cancelled = new JobResultDTO("11", JobTypes.RAG_QUERY, JobStatuses.CANCELLED, null, null, DONE);
        assertEquals("{\"jobId\":\"11\",\"type\":\"RAG_QUERY\",\"status\":\"CANCELLED\",\"completedAt\":\"" + DONE + "\"}",
                toJson(cancelled));
        assertValid(cancelled);
        assertTrue(echo().succeeded());
    }

    @Test
    void onlyFinalStatesAreAccepted() {
        for (String status : JobStatuses.ALL) {
            JobResultDTO result = new JobResultDTO("1", JobTypes.TEST_ECHO, status, null, null, DONE);
            assertEquals(JobStatuses.isFinal(status) ? Set.of() : Set.of("status"), violatedFields(result), status);
        }
    }

    @Test
    void requiredFieldsAreChecked() {
        assertEquals(Set.of("jobId", "type", "status", "completedAt"),
                violatedFields(new JobResultDTO(null, null, null, null, null, null)));
    }
}
