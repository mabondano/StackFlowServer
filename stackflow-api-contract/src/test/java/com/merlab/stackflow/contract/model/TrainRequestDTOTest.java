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
package com.merlab.stackflow.contract.model;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link TrainRequestDTO}. */
class TrainRequestDTOTest {

    @Test
    void readsTheDocumentedJson() {
        TrainRequestDTO request = fromJson("{\"datasetRef\":\"dataset:3\",\"algorithm\":\"kmeans\","
                + "\"params\":{\"k\":3,\"maxIterations\":200}}", TrainRequestDTO.class);
        assertEquals(new TrainRequestDTO("dataset:3", "kmeans", Map.of("k", 3, "maxIterations", 200)), request);
        assertEquals(request, roundTrip(request, TrainRequestDTO.class));
        assertValid(request);
        assertEquals("dataset", request.dataKind());
    }

    @Test
    void everyKindOfDataIsAccepted() {
        assertEquals("signal", TrainRequestDTO.of("signal:12", null).dataKind());
        assertEquals("file", TrainRequestDTO.of("file:7", null).dataKind());
        assertValid(TrainRequestDTO.of("signal:12", null));
        assertValid(TrainRequestDTO.of("file:7", Map.of("epochs", 20)));
        assertValid(TrainRequestDTO.of("dataset:999999999999999999", null));
        assertEquals("{\"datasetRef\":\"signal:12\"}", toJson(TrainRequestDTO.of("signal:12", null)));
    }

    @Test
    void dataRefIsChecked() {
        for (String ref : new String[] {"model:2", "dataset:0", "dataset:01", "dataset:", "dataset", "3", " dataset:3",
                "dataset:3 ", "DATASET:3", "dataset:12345678901234567890"}) {
            assertEquals(Set.of("datasetRef"), violatedFields(TrainRequestDTO.of(ref, null)), ref);
        }
        assertEquals(Set.of("datasetRef"), violatedFields(TrainRequestDTO.of(null, null)));
        assertNull(TrainRequestDTO.of(null, null).dataKind());
        assertNull(TrainRequestDTO.of("dataset", null).dataKind());
    }

    @Test
    void algorithmAndParamsAreLimited() {
        assertEquals(Set.of("algorithm"), violatedFields(new TrainRequestDTO("dataset:3", "", null)));
        assertEquals(Set.of("algorithm"), violatedFields(new TrainRequestDTO("dataset:3", "a".repeat(101), null)));
        Map<String, Object> tooMany = new HashMap<>();
        for (int i = 0; i <= TrainRequestDTO.MAX_PARAMS; i++) {
            tooMany.put("p" + i, i);
        }
        assertEquals(Set.of("params"), violatedFields(TrainRequestDTO.of("dataset:3", tooMany)));
        tooMany.remove("p0");
        assertValid(TrainRequestDTO.of("dataset:3", tooMany));
    }
}
