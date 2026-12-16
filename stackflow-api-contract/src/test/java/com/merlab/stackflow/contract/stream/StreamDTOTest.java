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
package com.merlab.stackflow.contract.stream;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link StreamDTO}. */
class StreamDTOTest {

    private static final WindowSpecDTO HOURLY = WindowSpecDTO.slidingTime(3_600_000, 60_000);

    @Test
    void readsTheDocumentedJson() {
        StreamDTO stream = new StreamDTO(3L, "EURUSD ticks", null, "WEBSOCKET", HOURLY, 4L, 1,
                Map.of("window", 5), 30, "RUNNING", null, 0L, 1L, "2026-12-05T12:00:00Z", null);
        String json = "{\"id\":3,\"name\":\"EURUSD ticks\",\"sourceType\":\"WEBSOCKET\",\"window\":{\"type\":\"SLIDING\","
                + "\"unit\":\"MILLISECONDS\",\"size\":3600000,\"slide\":60000},\"projectId\":4,\"pipelineVersion\":1,"
                + "\"config\":{\"window\":5},\"retentionDays\":30,\"state\":\"RUNNING\",\"droppedPoints\":0,\"createdBy\":1,"
                + "\"createdAt\":\"2026-12-05T12:00:00Z\"}";
        assertEquals(stream, fromJson(json, StreamDTO.class));
        assertEquals(json, toJson(stream));
        assertValid(stream);
        assertTrue(stream.running());
        assertEquals(30, stream.retentionDaysOrDefault());
    }

    @Test
    void requestOfEverySourceIsValid() {
        for (String source : StreamDTO.SOURCE_TYPE_PATTERN.split("[|]")) {
            StreamDTO request = StreamDTO.request("audio in", source, WindowSpecDTO.tumblingCount(4096), 2L, null);
            assertValid(request);
            assertEquals(request, roundTrip(request, StreamDTO.class));
            assertFalse(request.running());
            assertEquals(StreamDTO.DEFAULT_RETENTION_DAYS, request.retentionDaysOrDefault());
        }
    }

    @Test
    void everyStateIsAccepted() {
        for (String state : StreamDTO.STATE_PATTERN.split("[|]")) {
            assertValid(new StreamDTO(3L, "s", null, "REST", HOURLY, 9L, null, null, null, state, null, null, null,
                    null, null));
        }
        assertEquals(Set.of("state"),
                violatedFields(new StreamDTO(3L, "s", null, "REST", HOURLY, 9L, null, null, null, "PAUSED", null, null, null,
                        null, null)));
    }

    @Test
    void fieldsAreChecked() {
        assertEquals(Set.of("id", "name", "sourceType", "window", "projectId", "pipelineVersion", "retentionDays"),
                violatedFields(new StreamDTO(0L, " ", null, "KAFKA", null, null, 0, null, 0, null, null, null, null, null,
                        null)));
        assertEquals(Set.of("description", "retentionDays"), violatedFields(new StreamDTO(null, "s", "d".repeat(4_001),
                "REST", HOURLY, 9L, null, null, StreamDTO.MAX_RETENTION_DAYS + 1, null, null, null, null, null, null)));
    }

    @Test
    void windowIsValidatedInCascade() {
        assertEquals(Set.of("window.slide"), violatedFields(StreamDTO.request("s", "REST",
                new WindowSpecDTO("SLIDING", "COUNT", 100L, null), 9L, null)));
        assertEquals(Set.of("window.unit"), violatedFields(StreamDTO.request("s", "REST",
                new WindowSpecDTO("TUMBLING", "HOURS", 1L, null), 9L, null)));
    }
}
