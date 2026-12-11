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
package com.merlab.stackflow.contract.ml;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.mapper;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.core.type.TypeReference;
import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.job.JobResultDTO;
import com.merlab.stackflow.contract.job.JobStatuses;
import com.merlab.stackflow.contract.job.JobTypes;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of the ML algorithm DTOs: catalog entry, run request and run result. */
class AlgorithmDTOTest {

    private static AlgorithmDTO kmeans() {
        return new AlgorithmDTO("kmeans", List.of("k-means"), "k-means clustering", "clustering",
                "Partitions points into k clusters", "IMPLEMENTED", List.of("k", "maxIterations"), true);
    }

    private static AlgorithmResultDTO converged() {
        return new AlgorithmResultDTO(true, null, null, List.of(new AlgorithmActionResultDTO("train", null,
                List.of(0.25, 0.125))), Map.of("labels", List.of(1, 0)));
    }

    @Test
    void algorithmReadsTheDocumentedJsonShape() {
        String json = "{\"id\":\"kmeans\",\"aliases\":[\"k-means\"],\"displayName\":\"k-means clustering\","
                + "\"category\":\"clustering\",\"description\":\"Partitions points into k clusters\","
                + "\"status\":\"IMPLEMENTED\",\"parameters\":[\"k\",\"maxIterations\"],\"executable\":true}";
        assertEquals(kmeans(), fromJson(json, AlgorithmDTO.class));
        assertEquals(json, toJson(kmeans()));
        assertFalse(json.contains("implementationClass"));
    }

    @Test
    void catalogPageRoundTripsAndEveryStatusIsAccepted() {
        PageDTO<AlgorithmDTO> page = new PageDTO<>(List.of(kmeans()), 737, 0, 50);
        assertEquals(page, roundTrip(page, new TypeReference<PageDTO<AlgorithmDTO>>() {
        }));
        assertValid(page);
        for (String status : List.of("IMPLEMENTED", "INFRASTRUCTURE_ONLY", "EXPERIMENTAL")) {
            assertValid(new AlgorithmDTO("a", List.of(), "A", "c", "d", status, List.of(), false));
        }
    }

    @Test
    void algorithmFieldsAreChecked() {
        assertEquals(Set.of("id", "aliases", "displayName", "category", "description", "status", "parameters"),
                violatedFields(new AlgorithmDTO("", null, " ", null, "", "DONE", null, false)));
    }

    @Test
    void runDefaultsToAsyncAndAcceptsSync() {
        AlgorithmRunDTO run = fromJson("{\"params\":{\"k\":3},\"actions\":[{\"name\":\"fit\",\"data\":{\"x\":1}}]}",
                AlgorithmRunDTO.class);
        assertEquals(new AlgorithmRunDTO(Map.of("k", 3), null,
                List.of(new AlgorithmActionDTO("fit", Map.of("x", 1), null, null, null)), null), run);
        assertFalse(run.synchronous());
        assertValid(run);
        assertTrue(new AlgorithmRunDTO(null, null, null, "sync").synchronous());
        assertValid(new AlgorithmRunDTO(null, null, null, "async"));
        assertEquals("{}", toJson(new AlgorithmRunDTO(null, null, null, null)));
    }

    @Test
    void unknownModeIsRejected() {
        assertEquals(Set.of("mode"), violatedFields(new AlgorithmRunDTO(null, null, null, "SYNC")));
        assertEquals(Set.of("mode"), violatedFields(new AlgorithmRunDTO(null, null, null, "later")));
    }

    @Test
    void anActionNeedsAName() {
        assertEquals(Set.of("actions[0].name", "actions[0].errorEvery"), violatedFields(new AlgorithmRunDTO(null, null,
                List.of(new AlgorithmActionDTO(" ", null, null, null, 0)), null)));
    }

    @Test
    void resultReadsTheDocumentedJsonShape() {
        String json = "{\"success\":true,\"results\":[{\"name\":\"train\",\"errors\":[0.25,0.125]}],"
                + "\"state\":{\"labels\":[1,0]}}";
        assertEquals(converged(), fromJson(json, AlgorithmResultDTO.class));
        AlgorithmResultDTO failed = new AlgorithmResultDTO(false, "matrix is singular", "<div>chart</div>", null, null);
        assertEquals(failed, roundTrip(failed, AlgorithmResultDTO.class));
    }

    @Test
    void resultIsTheTypedResultOfAnMlJob() {
        JobResultDTO job = new JobResultDTO("7", JobTypes.ML_ALGORITHM, JobStatuses.COMPLETED, converged(), null,
                "2026-12-05T12:00:03Z");
        JobResultDTO read = fromJson(toJson(job), JobResultDTO.class);
        assertEquals(converged(), mapper().convertValue(read.result(), AlgorithmResultDTO.class));
    }
}
