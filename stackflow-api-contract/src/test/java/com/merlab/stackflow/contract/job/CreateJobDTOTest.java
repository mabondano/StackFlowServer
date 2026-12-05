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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CreateJobDTOTest {

    private static CreateJobDTO kmeans() {
        return new CreateJobDTO(JobTypes.ML_ALGORITHM, Map.of("algorithmId", "kmeans", "params", Map.of("k", 3)));
    }

    @Test
    void readsTheDocumentedJsonShapeWithNestedPayload() {
        CreateJobDTO job = fromJson(
                "{\"type\":\"ML_ALGORITHM\",\"payload\":{\"algorithmId\":\"kmeans\",\"params\":{\"k\":3}}}",
                CreateJobDTO.class);
        assertEquals(kmeans(), job);
    }

    @Test
    void roundTripKeepsListsAndNumbersInThePayload() {
        CreateJobDTO job = new CreateJobDTO(JobTypes.ML_PIPELINE,
                Map.of("pipelineId", 9, "signals", List.of(1, 2, 3), "dryRun", true));
        assertEquals(job, roundTrip(job, CreateJobDTO.class));
    }

    @Test
    void jsonHasOnlyTypeAndPayload() {
        assertEquals("{\"type\":\"TEST_ECHO\"}", toJson(new CreateJobDTO(JobTypes.TEST_ECHO, null)));
    }

    @Test
    void payloadIsOptional() {
        CreateJobDTO job = fromJson("{\"type\":\"TEST_ECHO\"}", CreateJobDTO.class);
        assertValid(job);
        assertEquals(Map.of(), job.payloadOrEmpty());
        assertEquals(kmeans().payload(), kmeans().payloadOrEmpty());
    }

    @Test
    void everyJobTypeIsAccepted() {
        for (String type : JobTypes.ALL) {
            assertValid(new CreateJobDTO(type, Map.of()));
        }
    }

    @Test
    void unknownMissingOrLowercaseTypeIsRejected() {
        for (String type : new String[] {"SCRIPT", "ml_algorithm", "ML_ALGORITHM ", "", null}) {
            assertEquals(Set.of("type"), violatedFields(new CreateJobDTO(type, Map.of())), "type " + type);
        }
    }

    @Test
    void patternAndListNameTheSameTypes() {
        Set<String> fromPattern = new HashSet<>(List.of(JobTypes.PATTERN.split("\\|")));
        assertEquals(new HashSet<>(JobTypes.ALL), fromPattern);
        assertEquals(JobTypes.ALL.size(), fromPattern.size());
        assertTrue(JobTypes.ALL.containsAll(List.of("ML_ALGORITHM", "ML_EXAMPLE", "ML_PIPELINE", "ML_SCENARIO",
                "RAG_QUERY", "RAG_SCENARIO", "RAG_INDEXING", "DATA_IMPORT", "MODELFORGE_TRAIN", "ML_PREDICT",
                "SCENARIO_REGRESSION", "POST_PROCESS", "TEST_ECHO")), "types of section 5.5 and Annex A.4");
    }
}
