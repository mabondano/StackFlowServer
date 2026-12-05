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

import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.stack.StackElementDTO;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link StreamPointDTO}, {@link StreamEventBatchDTO} and {@link StreamResultDTO}. */
class StreamEventBatchDTOTest {

    private static final StreamPointDTO TICK = StreamPointDTO.of(1_796_472_000_000L, 1.0841, 1.0843);

    @Test
    void batchReadsTheDocumentedJson() {
        StreamEventBatchDTO batch = StreamEventBatchDTO.of(TICK, StreamPointDTO.of(1_796_472_000_250L, 1.0842, 1.0844));
        String json = "{\"points\":[{\"timestamp\":1796472000000,\"values\":[1.0841,1.0843]},"
                + "{\"timestamp\":1796472000250,\"values\":[1.0842,1.0844]}]}";
        assertEquals(batch, fromJson(json, StreamEventBatchDTO.class));
        assertEquals(json, toJson(batch));
        assertValid(batch);
    }

    @Test
    void audioPointsNeedNoTimestamp() {
        StreamEventBatchDTO audio = StreamEventBatchDTO.of(StreamPointDTO.untimed(0.25), StreamPointDTO.untimed(-0.5));
        assertEquals("{\"points\":[{\"values\":[0.25]},{\"values\":[-0.5]}]}", toJson(audio));
        assertEquals(audio, roundTrip(audio, StreamEventBatchDTO.class));
        assertValid(audio);
    }

    @Test
    void batchIsLimited() {
        assertValid(new StreamEventBatchDTO(Collections.nCopies(StreamEventBatchDTO.MAX_POINTS, TICK)));
        assertEquals(Set.of("points"),
                violatedFields(new StreamEventBatchDTO(Collections.nCopies(StreamEventBatchDTO.MAX_POINTS + 1, TICK))));
        assertEquals(Set.of("points"), violatedFields(new StreamEventBatchDTO(List.of())));
        assertEquals(Set.of("points"), violatedFields(new StreamEventBatchDTO(null)));
    }

    @Test
    void pointsAreValidatedInCascade() {
        assertEquals(Set.of("points[1].timestamp", "points[2].values"), violatedFields(new StreamEventBatchDTO(List.of(
                TICK, new StreamPointDTO(-1L, List.of(1.0)), new StreamPointDTO(1L, List.of())))));
        assertEquals(Set.of("values"), violatedFields(new StreamPointDTO(1L,
                Collections.nCopies(StreamPointDTO.MAX_CHANNELS + 1, 0.0))));
        assertValid(new StreamPointDTO(0L, Collections.nCopies(StreamPointDTO.MAX_CHANNELS, 0.0)));
    }

    @Test
    void resultReadsTheDocumentedJson() {
        StreamResultDTO result = new StreamResultDTO(3L, 118, 1_796_468_400_000L, 1_796_472_000_000L, 14_400, null,
                Map.of("mean", 1.0842), null, "2026-12-05T12:00:00.120Z");
        String json = "{\"streamId\":3,\"windowIndex\":118,\"windowStart\":1796468400000,\"windowEnd\":1796472000000,"
                + "\"pointCount\":14400,\"metrics\":{\"mean\":1.0842},\"producedAt\":\"2026-12-05T12:00:00.120Z\"}";
        assertEquals(result, fromJson(json, StreamResultDTO.class));
        assertEquals(json, toJson(result));
        assertValid(result);
        assertTrue(result.succeeded());
    }

    @Test
    void countWindowsAndFailedWindows() {
        StreamResultDTO audio = new StreamResultDTO(2L, 0, 0L, 4_096L, 4_096,
                List.of(StackElementDTO.ofValue("VECTOR", List.of(0.1, 0.2))), null, null, "2026-12-05T12:00:00Z");
        assertEquals(audio, roundTrip(audio, StreamResultDTO.class));
        assertValid(audio);
        StreamResultDTO failed = new StreamResultDTO(2L, 1, 4_096L, 8_192L, 4_096, null, null,
                new ErrorDTO("PIPELINE_FAILED", 500, "fft: empty input", null, null), "2026-12-05T12:00:01Z");
        assertEquals(failed, roundTrip(failed, StreamResultDTO.class));
        assertFalse(failed.succeeded());
        assertEquals(Set.of("streamId", "windowIndex", "windowStart", "windowEnd", "pointCount", "producedAt"),
                violatedFields(new StreamResultDTO(0L, -1, null, -1L, -1, null, null, null, "")));
    }
}
