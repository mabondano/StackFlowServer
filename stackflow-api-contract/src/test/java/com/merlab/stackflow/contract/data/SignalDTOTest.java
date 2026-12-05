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
package com.merlab.stackflow.contract.data;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link SignalDTO} and {@link SignalDataPageDTO}. */
class SignalDTOTest {

    private static SignalDTO voice() {
        return new SignalDTO(12L, "voice", null, 4L, "V", 44_100.0, 88_200, Map.of("channel", 0, "sourceFile", "7"),
                "2026-12-05T12:00:00Z");
    }

    @Test
    void signalReadsTheDocumentedJsonShape() {
        String json = "{\"id\":12,\"name\":\"voice\",\"projectId\":4,\"unit\":\"V\",\"sampleRate\":44100.0,"
                + "\"length\":88200,\"meta\":{\"channel\":0,\"sourceFile\":\"7\"},\"createdAt\":\"2026-12-05T12:00:00Z\"}";
        assertEquals(voice(), fromJson(json, SignalDTO.class));
        assertEquals(voice(), roundTrip(voice(), SignalDTO.class));
        assertValid(voice());
    }

    @Test
    void requestNeedsOnlyAName() {
        SignalDTO request = SignalDTO.request("EURUSD close", null, "EUR", null);
        assertEquals("{\"name\":\"EURUSD close\",\"unit\":\"EUR\",\"length\":0}", toJson(request));
        assertEquals(request, fromJson("{\"name\":\"EURUSD close\",\"unit\":\"EUR\"}", SignalDTO.class));
        assertValid(request);
    }

    @Test
    void signalFieldsAreChecked() {
        assertEquals(Set.of("id", "name", "projectId", "unit", "sampleRate", "length"),
                violatedFields(new SignalDTO(0L, "", null, -1L, "u".repeat(51), 0.0, -1, null, null)));
        assertEquals(Set.of("name"), violatedFields(SignalDTO.request("n".repeat(151), null, null, null)));
    }

    @Test
    void dataPageReadsTheDocumentedJsonShape() {
        SignalDataPageDTO page = new SignalDataPageDTO(12, 0, 4, 88_200, List.of(0.0, 0.12, 0.25, 0.31), null);
        String json = "{\"signalId\":12,\"offset\":0,\"limit\":4,\"total\":88200,\"values\":[0.0,0.12,0.25,0.31]}";
        assertEquals(page, fromJson(json, SignalDataPageDTO.class));
        assertEquals(json, toJson(page));
        assertValid(page);
        assertTrue(page.hasMore());
    }

    @Test
    void lastPageAndTimestampedSamples() {
        SignalDataPageDTO last = new SignalDataPageDTO(30, 2, 10, 4, List.of(1.0851, 1.0849),
                List.of("2026-12-04T09:00:00Z", "2026-12-04T10:00:00Z"));
        assertEquals(last, roundTrip(last, SignalDataPageDTO.class));
        assertValid(last);
        assertFalse(last.hasMore());
        assertFalse(new SignalDataPageDTO(30, 0, 10, 0, List.of(), null).hasMore());
    }

    @Test
    void pageLimitsAreEnforced() {
        assertEquals(Set.of("signalId", "offset", "limit", "total", "values"),
                violatedFields(new SignalDataPageDTO(0, -1, 0, -1, null, null)));
        assertEquals(Set.of("limit"), violatedFields(
                new SignalDataPageDTO(1, 0, SignalDataPageDTO.MAX_LIMIT + 1, 0, List.of(), null)));
        List<Double> tooMany = Collections.nCopies(SignalDataPageDTO.MAX_LIMIT + 1, 0.0);
        assertEquals(Set.of("values"), violatedFields(
                new SignalDataPageDTO(1, 0, SignalDataPageDTO.MAX_LIMIT, tooMany.size(), tooMany, null)));
        assertTrue(SignalDataPageDTO.DEFAULT_LIMIT <= SignalDataPageDTO.MAX_LIMIT);
    }
}
