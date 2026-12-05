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
package com.merlab.stackflow.contract.operation;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.stack.StackElementDTO;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OperationExecuteDTOTest {

    private static final StackElementDTO SIGNAL = StackElementDTO.ofRef("SIGNAL", "signal:12");
    private static final StackElementDTO CUTOFF = StackElementDTO.ofValue("SCALAR", 8000);

    private static OperationExecuteDTO lowPass() {
        return new OperationExecuteDTO(List.of(SIGNAL, CUTOFF), Map.of("order", 4));
    }

    @Test
    void executeReadsTheDocumentedJsonShape() {
        String json = "{\"inputs\":[{\"type\":\"SIGNAL\",\"ref\":\"signal:12\"},{\"type\":\"SCALAR\",\"value\":8000}],"
                + "\"params\":{\"order\":4}}";
        assertEquals(lowPass(), fromJson(json, OperationExecuteDTO.class));
        assertEquals(json, toJson(lowPass()));
        assertValid(lowPass());
    }

    @Test
    void paramsAreOptionalAndInputsMayBeEmpty() {
        OperationExecuteDTO noParams = fromJson("{\"inputs\":[{\"type\":\"SCALAR\",\"value\":2}]}",
                OperationExecuteDTO.class);
        assertEquals(new OperationExecuteDTO(List.of(StackElementDTO.ofValue("SCALAR", 2)), null), noParams);
        assertValid(noParams);
        assertValid(new OperationExecuteDTO(List.of(), null));
    }

    @Test
    void inputsAreRequiredAndLimited() {
        assertEquals(Set.of("inputs"), violatedFields(new OperationExecuteDTO(null, Map.of())));
        List<StackElementDTO> tooMany = Collections.nCopies(OperationExecuteDTO.MAX_INPUTS + 1, CUTOFF);
        assertEquals(Set.of("inputs"), violatedFields(new OperationExecuteDTO(tooMany, null)));
        assertValid(new OperationExecuteDTO(Collections.nCopies(OperationExecuteDTO.MAX_INPUTS, CUTOFF), null));
    }

    @Test
    void eachInputIsValidatedInCascade() {
        OperationExecuteDTO broken = new OperationExecuteDTO(List.of(SIGNAL,
                new StackElementDTO("SCALAR", "signal:1", 3, null),
                StackElementDTO.ofRef("SIGNAL", "signal:0")), null);
        assertEquals(Set.of("inputs[1].value", "inputs[2].ref"), violatedFields(broken));
    }

    @Test
    void resultRoundTripsWithRefsAndValues() {
        OperationResultDTO result = new OperationResultDTO(List.of(StackElementDTO.ofRef("SIGNAL", "signal:31"),
                StackElementDTO.ofValue("VECTOR", List.of(0.25, 0.5))));
        assertEquals(result, roundTrip(result, OperationResultDTO.class));
        assertValid(result);
        assertEquals("{\"outputs\":[{\"type\":\"SIGNAL\",\"ref\":\"signal:31\"}]}",
                toJson(new OperationResultDTO(List.of(StackElementDTO.ofRef("SIGNAL", "signal:31")))));
    }

    @Test
    void resultOutputsAreRequiredAndValidated() {
        assertValid(new OperationResultDTO(List.of()));
        assertEquals(Set.of("outputs"), violatedFields(new OperationResultDTO(null)));
        assertEquals(Set.of("outputs[0].value"),
                violatedFields(new OperationResultDTO(List.of(new StackElementDTO("SCALAR", null, null, null)))));
    }
}
