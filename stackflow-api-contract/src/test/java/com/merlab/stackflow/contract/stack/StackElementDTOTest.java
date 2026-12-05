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
package com.merlab.stackflow.contract.stack;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violations;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class StackElementDTOTest {

    @Test
    void readsTheDocumentedExamples() {
        assertEquals(StackElementDTO.ofRef("SIGNAL", "signal:12"),
                fromJson("{\"type\":\"SIGNAL\",\"ref\":\"signal:12\"}", StackElementDTO.class));
        assertEquals(StackElementDTO.ofValue("SCALAR", 8000),
                fromJson("{\"type\":\"SCALAR\",\"value\":8000}", StackElementDTO.class));
        assertEquals(new StackElementDTO("VECTOR", null, List.of(1.0, 2.5, 3.0), Map.of("unit", "V")),
                fromJson("{\"type\":\"VECTOR\",\"value\":[1.0,2.5,3.0],\"meta\":{\"unit\":\"V\"}}",
                        StackElementDTO.class));
    }

    @Test
    void jsonHasNoExtraProperties() {
        assertEquals("{\"type\":\"SIGNAL\",\"ref\":\"signal:12\"}", toJson(StackElementDTO.ofRef("SIGNAL", "signal:12")));
        assertEquals("{\"type\":\"TEXT\",\"value\":\"hello\"}", toJson(StackElementDTO.ofValue("TEXT", "hello")));
    }

    @Test
    void inlineValuesOfEveryShapeRoundTripAndAreValid() {
        for (StackElementDTO element : List.of(
                StackElementDTO.ofValue("SCALAR", 0.5),
                StackElementDTO.ofValue("VECTOR", List.of(1, 2, 3)),
                StackElementDTO.ofValue("COMPLEX_VECTOR", List.of(List.of(1.0, 0.0), List.of(0.0, -1.0))),
                StackElementDTO.ofValue("TEXT", "close"))) {
            assertEquals(element, roundTrip(element, StackElementDTO.class));
            assertValid(element);
        }
    }

    @Test
    void everyRefKindIsAccepted() {
        assertValid(StackElementDTO.ofRef("SIGNAL", "signal:12"));
        assertValid(StackElementDTO.ofRef("DATASET", "dataset:3"));
        assertValid(StackElementDTO.ofRef("IMAGE", "file:7"));
        assertValid(StackElementDTO.ofRef("MODEL_REF", "model:5"));
    }

    @Test
    void refAndValueTogetherOrNeitherIsRejected() {
        assertEquals(Set.of("value"), violatedFields(new StackElementDTO("SIGNAL", "signal:12", 1, null)));
        assertEquals(Set.of("value"), violatedFields(new StackElementDTO("SIGNAL", null, null, null)));
        assertTrue(violations(new StackElementDTO("SIGNAL", null, null, null)).iterator().next().getMessage()
                .contains("exactly one of ref and value"));
    }

    @Test
    void badRefsAreRejected() {
        for (String ref : new String[] {"signal:0", "signal:-1", "signal:x", "Signal:1", "user:1", "signal:",
                "signal:1/../2", "signal:12345678901234567890"}) {
            assertEquals(Set.of("ref"), violatedFields(StackElementDTO.ofRef("SIGNAL", ref)), ref);
        }
    }

    @Test
    void inlineListIsLimited() {
        List<Double> max = new ArrayList<>(Collections.nCopies(StackElementDTO.MAX_INLINE_VALUES, 1.0));
        assertValid(StackElementDTO.ofValue("VECTOR", max));
        max.add(1.0);
        assertEquals(Set.of("value"), violatedFields(StackElementDTO.ofValue("VECTOR", max)));
    }

    @Test
    void typeIsRequiredAndKnown() {
        assertEquals(Set.of("type"), violatedFields(StackElementDTO.ofValue(null, 1)));
        assertEquals(Set.of("type"), violatedFields(StackElementDTO.ofValue("MATRIX", 1)));
    }
}
