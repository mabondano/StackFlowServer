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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RpnEvaluateDTOTest {

    private static final StackElementDTO SIGNAL = StackElementDTO.ofRef("SIGNAL", "signal:12");

    @Test
    void evaluateReadsTheDocumentedJsonShape() {
        String json = "{\"expression\":\"norm 0.2 lpf fft\",\"inputs\":[{\"type\":\"SIGNAL\",\"ref\":\"signal:12\"}]}";
        RpnEvaluateDTO evaluate = new RpnEvaluateDTO("norm 0.2 lpf fft", List.of(SIGNAL));
        assertEquals(evaluate, fromJson(json, RpnEvaluateDTO.class));
        assertEquals(json, toJson(evaluate));
        assertValid(evaluate);
    }

    @Test
    void pureArithmeticNeedsNoInputs() {
        RpnEvaluateDTO arithmetic = new RpnEvaluateDTO("2 3 + 4 *", List.of());
        assertEquals(arithmetic, roundTrip(arithmetic, RpnEvaluateDTO.class));
        assertValid(arithmetic);
    }

    @Test
    void expressionIsRequiredAndLimited() {
        assertEquals(Set.of("expression"), violatedFields(new RpnEvaluateDTO(" ", List.of())));
        assertEquals(Set.of("expression"),
                violatedFields(new RpnEvaluateDTO("x".repeat(RpnEvaluateDTO.MAX_EXPRESSION_LENGTH + 1), List.of())));
        assertValid(new RpnEvaluateDTO("x".repeat(RpnEvaluateDTO.MAX_EXPRESSION_LENGTH), List.of()));
    }

    @Test
    void inputsAreRequiredLimitedAndValidated() {
        assertValid(new RpnEvaluateDTO("gsin", null));
        assertEquals(Set.of("inputs"), violatedFields(new RpnEvaluateDTO("fft", Collections.nCopies(65, SIGNAL))));
        assertEquals(Set.of("inputs[0].ref"),
                violatedFields(new RpnEvaluateDTO("fft", List.of(StackElementDTO.ofRef("SIGNAL", "signal:abc")))));
    }

    @Test
    void resultRoundTripsAndExposesTheTop() {
        RpnResultDTO result = new RpnResultDTO(List.of(StackElementDTO.ofValue("SCALAR", 1.5),
                StackElementDTO.ofRef("COMPLEX_VECTOR", "signal:32")));
        assertEquals(result, roundTrip(result, RpnResultDTO.class));
        assertValid(result);
        assertEquals(StackElementDTO.ofRef("COMPLEX_VECTOR", "signal:32"), result.top());
        assertEquals("{\"stack\":[{\"type\":\"COMPLEX_VECTOR\",\"ref\":\"signal:32\"}]}",
                toJson(new RpnResultDTO(List.of(StackElementDTO.ofRef("COMPLEX_VECTOR", "signal:32")))));
    }

    @Test
    void emptyResultHasNoTopAndNullStackIsRejected() {
        assertNull(new RpnResultDTO(List.of()).top());
        assertValid(new RpnResultDTO(List.of()));
        assertEquals(Set.of("stack"), violatedFields(new RpnResultDTO(null)));
    }

    @Test
    void variablesHaveANameAndAValidValue() {
        StackElementDTO one = StackElementDTO.ofValue("SCALAR", 1);
        RpnEvaluateDTO named = new RpnEvaluateDTO("a b_2 +", null, Map.of("a", SIGNAL, "b_2", SIGNAL));
        assertEquals(named, roundTrip(named, RpnEvaluateDTO.class));
        assertValid(named);
        for (String name : List.of("", "2a", "my signal", "'a'", "+")) {
            assertEquals(1, violatedFields(new RpnEvaluateDTO("a", null, Map.of(name, one))).size(), name);
        }
        StackElementDTO wrong = StackElementDTO.ofRef("SIGNAL", "a");
        assertEquals(1, violatedFields(new RpnEvaluateDTO("a", null, Map.of("a", wrong))).size());
    }

    @Test
    void plotsTravelWithTheirTitle() {
        StackElementDTO plot = new StackElementDTO("SIGNAL", null, List.of(1.0, 2.0), Map.of("title", "Raw"));
        RpnResultDTO result = new RpnResultDTO(List.of(plot), List.of(plot), List.of("signal:12"));
        assertEquals(result, roundTrip(result, RpnResultDTO.class));
        assertValid(result);
    }
}
