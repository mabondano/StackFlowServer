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

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class JobEventsDTOTest {

    private static JobEventDTO fftDone() {
        return new JobEventDTO(3, "2026-12-05T12:00:02Z", "fft", "COMPLETED", "1024 samples");
    }

    private static JobEventsDTO running() {
        return new JobEventsDTO("42", JobStatuses.RUNNING, 3,
                List.of(new JobEventDTO(2, "2026-12-05T12:00:01Z", "fft", "STARTED", null), fftDone()));
    }

    @Test
    void eventReadsTheDocumentedJsonShape() {
        String json = "{\"sequence\":3,\"timestamp\":\"2026-12-05T12:00:02Z\",\"node\":\"fft\","
                + "\"status\":\"COMPLETED\",\"message\":\"1024 samples\"}";
        assertEquals(fftDone(), fromJson(json, JobEventDTO.class));
        assertEquals(json, toJson(fftDone()));
    }

    @Test
    void roundTripKeepsEventsInOrder() {
        assertEquals(running(), roundTrip(running(), JobEventsDTO.class));
        assertValid(running());
    }

    @Test
    void emptyPollKeepsTheSequenceAndIsValid() {
        JobEventsDTO empty = fromJson("{\"jobId\":\"42\",\"status\":\"RUNNING\",\"nextSequence\":3,\"events\":[]}",
                JobEventsDTO.class);
        assertEquals(new JobEventsDTO("42", JobStatuses.RUNNING, 3, List.of()), empty);
        assertValid(empty);
        assertValid(new JobEventsDTO("43", JobStatuses.PENDING, 0, List.of()));
    }

    @Test
    void finishedTellsWhenPollingCanStop() {
        assertFalse(running().finished());
        assertTrue(new JobEventsDTO("42", JobStatuses.FAILED, 3, List.of()).finished());
    }

    @Test
    void eventFieldsAreChecked() {
        assertValid(new JobEventDTO(1, "2026-12-05T12:00:00Z", null, "STARTED", null));
        assertEquals(Set.of("sequence", "timestamp", "status"), violatedFields(new JobEventDTO(0, "", null, null, null)));
        assertEquals(Set.of("node", "status"),
                violatedFields(new JobEventDTO(1, "t", "n".repeat(201), "s".repeat(51), null)));
    }

    @Test
    void eventsAreValidatedInCascade() {
        JobEventsDTO broken = new JobEventsDTO("42", JobStatuses.RUNNING, 1,
                List.of(new JobEventDTO(1, "2026-12-05T12:00:00Z", null, "", null)));
        assertEquals(Set.of("events[0].status"), violatedFields(broken));
    }

    @Test
    void requiredFieldsAndJobStateAreChecked() {
        assertEquals(Set.of("jobId", "status", "nextSequence", "events"),
                violatedFields(new JobEventsDTO("", "DONE", -1, null)));
    }
}
