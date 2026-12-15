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
package com.merlab.stackflow.contract.scenario;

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
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link ScenarioCompareDTO} and {@link ScenarioDifferenceDTO}. */
class ScenarioCompareDTOTest {

    private static final ScenarioDifferenceDTO INERTIA = new ScenarioDifferenceDTO("metrics.inertia", 12.4, 12.9, 0.5);

    @Test
    void readsTheDocumentedJson() {
        ScenarioCompareDTO compare = new ScenarioCompareDTO(17L, 23L, false, 1, List.of(INERTIA), List.of("config"),
                ScenarioCompareDTO.DEFAULT_TOLERANCE);
        String json = "{\"runA\":17,\"runB\":23,\"equal\":false,\"differenceCount\":1,\"differences\":[{\"path\":"
                + "\"metrics.inertia\",\"a\":12.4,\"b\":12.9,\"delta\":0.5}],\"changed\":[\"config\"],\"tolerance\":1.0E-9}";
        assertEquals(compare, fromJson(json, ScenarioCompareDTO.class));
        assertEquals(json, toJson(compare));
        assertValid(compare);
        assertFalse(compare.truncated());
    }

    @Test
    void equalRunsHaveNoDifferences() {
        ScenarioCompareDTO equal = new ScenarioCompareDTO(17L, 23L, true, 0, List.of(), List.of(), 0.001);
        assertEquals(equal, roundTrip(equal, ScenarioCompareDTO.class));
        assertEquals("{\"runA\":17,\"runB\":23,\"equal\":true,\"differenceCount\":0,\"differences\":[],"
                + "\"changed\":[],\"tolerance\":0.001}", toJson(equal));
        assertValid(equal);
    }

    @Test
    void differencesOfEveryKindRoundTrip() {
        List<ScenarioDifferenceDTO> differences = List.of(
                new ScenarioDifferenceDTO("outputs", 2, 3, 1.0),
                new ScenarioDifferenceDTO("outputs[0].type", "VECTOR", "SIGNAL", null),
                new ScenarioDifferenceDTO("outputs[0].value[3]", 0.25, 0.75, 0.5),
                new ScenarioDifferenceDTO("metrics.sharpe", null, 1.3, null));
        ScenarioCompareDTO compare = new ScenarioCompareDTO(1L, 2L, false, 4, differences,
                List.of("program", "config", "data"), 0.0);
        assertEquals(compare, roundTrip(compare, ScenarioCompareDTO.class));
        assertValid(compare);
    }

    @Test
    void longListsAreTruncated() {
        ScenarioCompareDTO many = new ScenarioCompareDTO(1L, 2L, false, 5_000,
                Collections.nCopies(ScenarioCompareDTO.MAX_DIFFERENCES, INERTIA), List.of(), 0.0);
        assertValid(many);
        assertTrue(many.truncated());
        assertEquals(Set.of("differences"), violatedFields(new ScenarioCompareDTO(1L, 2L, false, 101,
                Collections.nCopies(ScenarioCompareDTO.MAX_DIFFERENCES + 1, INERTIA), List.of(), 0.0)));
    }

    @Test
    void fieldsAreChecked() {
        assertEquals(Set.of("runA", "runB", "differenceCount", "differences", "changed", "tolerance"),
                violatedFields(new ScenarioCompareDTO(null, 0L, true, -1, null, null, -0.1)));
        assertEquals(Set.of("differences[0].path", "differences[0].delta"), violatedFields(new ScenarioCompareDTO(
                1L, 2L, false, 1, List.of(new ScenarioDifferenceDTO(" ", 1, 2, -1.0)), List.of(), 0.0)));
    }
}
