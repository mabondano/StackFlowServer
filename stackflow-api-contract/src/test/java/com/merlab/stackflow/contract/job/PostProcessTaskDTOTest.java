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

import com.fasterxml.jackson.core.type.TypeReference;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PostProcessTaskDTOTest {

    private static PostProcessTaskDTO started() {
        return new PostProcessTaskDTO(5L, JobTypes.DATA_IMPORT, Map.of("target", "dataset:3"), JobStatuses.COMPLETED,
                "STARTED", "43", "2026-12-05T12:00:00Z");
    }

    @Test
    void readsTheDocumentedJsonShape() {
        String json = "{\"id\":5,\"jobType\":\"DATA_IMPORT\",\"payload\":{\"target\":\"dataset:3\"},"
                + "\"onStatus\":\"COMPLETED\",\"status\":\"STARTED\",\"startedJobId\":\"43\","
                + "\"createdAt\":\"2026-12-05T12:00:00Z\"}";
        assertEquals(started(), fromJson(json, PostProcessTaskDTO.class));
        assertEquals(json, toJson(started()));
    }

    @Test
    void listOfTasksRoundTrips() {
        List<PostProcessTaskDTO> tasks = List.of(started(),
                new PostProcessTaskDTO(6L, JobTypes.ML_PREDICT, null, JobStatuses.FAILED, "WAITING", null,
                        "2026-12-05T12:00:00Z"));
        assertEquals(tasks, roundTrip(tasks, new TypeReference<List<PostProcessTaskDTO>>() {
        }));
        tasks.forEach(t -> assertValid(t));
    }

    @Test
    void requestNeedsOnlyTheJobTypeAndTriggersOnCompleted() {
        PostProcessTaskDTO request = fromJson("{\"jobType\":\"TEST_ECHO\"}", PostProcessTaskDTO.class);
        assertEquals(PostProcessTaskDTO.request(JobTypes.TEST_ECHO, null, null), request);
        assertValid(request);
        assertEquals(JobStatuses.COMPLETED, request.triggerStatus());
        assertEquals(JobStatuses.FAILED,
                PostProcessTaskDTO.request(JobTypes.TEST_ECHO, null, JobStatuses.FAILED).triggerStatus());
    }

    @Test
    void onlyFinalStatesCanTrigger() {
        for (String status : JobStatuses.ALL) {
            PostProcessTaskDTO task = PostProcessTaskDTO.request(JobTypes.TEST_ECHO, null, status);
            assertEquals(JobStatuses.isFinal(status) ? Set.of() : Set.of("onStatus"), violatedFields(task), status);
        }
    }

    @Test
    void unknownValuesAreRejected() {
        assertEquals(Set.of("id", "jobType", "status"),
                violatedFields(new PostProcessTaskDTO(0L, "SCRIPT", null, null, "DONE", null, null)));
        assertEquals(Set.of("jobType"), violatedFields(PostProcessTaskDTO.request(null, null, null)));
    }
}
