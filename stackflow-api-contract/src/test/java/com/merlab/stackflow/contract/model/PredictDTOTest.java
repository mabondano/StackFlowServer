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

import com.merlab.stackflow.contract.stack.StackElementDTO;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link PredictRequestDTO} and {@link PredictResultDTO}. */
class PredictDTOTest {

    private static final StackElementDTO FEATURES = StackElementDTO.ofValue("VECTOR", List.of(1.0841, 0.012, 0.32));

    @Test
    void requestReadsTheDocumentedJson() {
        PredictRequestDTO request = fromJson("{\"inputs\":[{\"type\":\"VECTOR\",\"value\":[1.0841,0.012,0.32]}]}",
                PredictRequestDTO.class);
        assertEquals(PredictRequestDTO.of(FEATURES), request);
        assertEquals("{\"inputs\":[{\"type\":\"VECTOR\",\"value\":[1.0841,0.012,0.32]}]}", toJson(request));
        assertValid(request);
    }

    @Test
    void requestWithRefsAndAVersion() {
        PredictRequestDTO request = new PredictRequestDTO(List.of(StackElementDTO.ofRef("SIGNAL", "signal:12")), 2);
        assertEquals(request, roundTrip(request, PredictRequestDTO.class));
        assertValid(request);
    }

    @Test
    void requestIsChecked() {
        assertEquals(Set.of("inputs", "version"), violatedFields(new PredictRequestDTO(List.of(), 0)));
        assertEquals(Set.of("inputs"), violatedFields(new PredictRequestDTO(null, null)));
        assertEquals(Set.of("inputs"), violatedFields(new PredictRequestDTO(
                Collections.nCopies(PredictRequestDTO.MAX_INPUTS + 1, FEATURES), null)));
        assertValid(new PredictRequestDTO(Collections.nCopies(PredictRequestDTO.MAX_INPUTS, FEATURES), null));
        assertEquals(Set.of("inputs[0].ref"), violatedFields(PredictRequestDTO.of(
                StackElementDTO.ofRef("SIGNAL", "signal:x"))));
    }

    @Test
    void resultReadsTheDocumentedJson() {
        PredictResultDTO result = new PredictResultDTO(2L, 3, List.of(StackElementDTO.ofValue("SCALAR", 1)), 4);
        String json = "{\"modelId\":2,\"modelVersion\":3,\"outputs\":[{\"type\":\"SCALAR\",\"value\":1}],\"latencyMs\":4}";
        assertEquals(result, fromJson(json, PredictResultDTO.class));
        assertEquals(json, toJson(result));
        assertValid(result);
        assertEquals(StackElementDTO.ofValue("SCALAR", 1), result.top());
    }

    @Test
    void resultIsChecked() {
        PredictResultDTO empty = new PredictResultDTO(2L, 1, List.of(), 0);
        assertValid(empty);
        assertNull(empty.top());
        assertEquals(Set.of("modelId", "modelVersion", "outputs", "latencyMs"),
                violatedFields(new PredictResultDTO(0L, 0, null, -1)));
    }
}
