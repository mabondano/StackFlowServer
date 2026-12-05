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
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.core.type.TypeReference;
import com.merlab.stackflow.contract.common.PageDTO;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link SignalGroupDTO} and {@link DatasetDTO}. */
class DatasetDTOTest {

    private static final String CREATED = "2026-12-05T12:00:00Z";

    private static DatasetDTO eurusd() {
        return new DatasetDTO(3, "EURUSD H1", List.of("time", "open", "high", "low", "close", "volume"), 8_760,
                "OHLCV_CSV", "IMPORT", CREATED);
    }

    @Test
    void groupReadsTheDocumentedJsonShape() {
        SignalGroupDTO group = new SignalGroupDTO(2L, "stereo take 1", null, List.of(12L, 13L), CREATED);
        String json = "{\"id\":2,\"name\":\"stereo take 1\",\"signalIds\":[12,13],\"createdAt\":\"2026-12-05T12:00:00Z\"}";
        assertEquals(group, fromJson(json, SignalGroupDTO.class));
        assertEquals(json, toJson(group));
        assertValid(group);
    }

    @Test
    void groupRequestAndChecks() {
        SignalGroupDTO request = SignalGroupDTO.request("strategy A", "EURUSD and GBPUSD");
        assertEquals(request, roundTrip(request, SignalGroupDTO.class));
        assertValid(request);
        assertEquals(Set.of("id", "name", "signalIds"), violatedFields(new SignalGroupDTO(0L, "", null, null, null)));
        assertEquals(Set.of("signalIds[1].<list element>"),
                violatedFields(new SignalGroupDTO(1L, "g", null, Arrays.asList(12L, 0L), CREATED)));
    }

    @Test
    void datasetReadsTheDocumentedJsonShape() {
        String json = "{\"id\":3,\"name\":\"EURUSD H1\",\"columns\":[\"time\",\"open\",\"high\",\"low\",\"close\","
                + "\"volume\"],\"rows\":8760,\"format\":\"OHLCV_CSV\",\"origin\":\"IMPORT\",\"createdAt\":\"" + CREATED + "\"}";
        assertEquals(eurusd(), fromJson(json, DatasetDTO.class));
        assertEquals(json, toJson(eurusd()));
    }

    @Test
    void datasetsOfEveryOriginRoundTripInAPage() {
        PageDTO<DatasetDTO> page = new PageDTO<>(List.of(eurusd(),
                new DatasetDTO(4, "customers", List.of("id", "age"), 120, null, "DB", CREATED),
                new DatasetDTO(5, "rag answers", List.of("question", "answer"), 0, null, "JOB", CREATED)), 3, 0, 50);
        assertEquals(page, roundTrip(page, new TypeReference<PageDTO<DatasetDTO>>() {
        }));
        assertValid(page);
        assertTrue(toJson(page.items().get(1)).indexOf("format") < 0);
    }

    @Test
    void datasetFieldsAreChecked() {
        assertEquals(Set.of("id", "name", "columns", "rows", "origin", "createdAt"),
                violatedFields(new DatasetDTO(0, " ", null, -1, null, null, null)));
        assertEquals(Set.of("format", "origin"),
                violatedFields(new DatasetDTO(1, "d", List.of(), 0, "WAV", "UPLOAD", CREATED)));
        assertEquals(Set.of("columns[1].<list element>"),
                violatedFields(new DatasetDTO(1, "d", List.of("a", ""), 0, null, "JOB", CREATED)));
    }
}
