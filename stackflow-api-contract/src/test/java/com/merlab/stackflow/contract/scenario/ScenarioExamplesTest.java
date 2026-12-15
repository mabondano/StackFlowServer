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
import static com.merlab.stackflow.contract.support.JsonTestSupport.mapper;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.fasterxml.jackson.databind.JsonNode;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.job.JobDTO;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Every example of {@link ScenarioExamples} fits its DTO and is valid. */
class ScenarioExamplesTest {

    @Test
    void everyExampleIsValid() throws Exception {
        assertNull(scenario(ScenarioExamples.CREATE_DRAFT).projectId());
        assertEquals("signal:12", scenario(ScenarioExamples.CREATE).data().get(0).ref());
        assertEquals(4, scenario(ScenarioExamples.UPDATE).projectId());
        assertEquals("READY", scenario(ScenarioExamples.SCENARIO).status());
        JsonNode items = mapper().readTree(ScenarioExamples.PAGE).get("items");
        assertEquals(2, items.size());
        for (JsonNode one : items) {
            scenario(one.toString());
        }
        assertValid(fromJson(ScenarioExamples.ADD_DATA, ScenarioEntityDTO.class));
        assertValid(fromJson(ScenarioExamples.DATA, ScenarioEntityDTO.class));
        for (JsonNode one : mapper().readTree(ScenarioExamples.DATA_LIST)) {
            assertValid(fromJson(one.toString(), ScenarioEntityDTO.class));
        }
        for (String json : new String[] {ScenarioExamples.ERROR_DATA, ScenarioExamples.ERROR_REF,
            ScenarioExamples.ERROR_NOT_CREATOR, ScenarioExamples.ERROR_DELETE, ScenarioExamples.ERROR_NOT_FOUND,
            ScenarioExamples.ERROR_NO_DATA, ScenarioExamples.ERROR_NOT_READY, ScenarioExamples.ERROR_NONE_READY,
            ScenarioExamples.ERROR_NOT_MEMBER, ScenarioExamples.ERROR_WRONG_RUN, ScenarioExamples.ERROR_NO_RESULT,
            ScenarioExamples.ERROR_NO_RUN, ScenarioExamples.ERROR_NO_GOLDEN}) {
            assertValid(fromJson(json, ErrorDTO.class));
        }
    }

    @Test
    void theExamplesOfTheReferenceAreValid() {
        ScenarioCompareDTO compare = fromJson(ScenarioExamples.COMPARE, ScenarioCompareDTO.class);
        assertValid(compare);
        assertEquals(compare.differenceCount(), compare.differences().size());
        ScenarioGoldenDTO golden = fromJson(ScenarioExamples.GOLDEN, ScenarioGoldenDTO.class);
        assertValid(golden);
        ScenarioDTO scenario = fromJson(ScenarioExamples.GOLDEN_SCENARIO, ScenarioDTO.class);
        assertValid(scenario);
        assertEquals(golden.runId(), scenario.goldenRunId());
        assertValid(fromJson(ScenarioExamples.REGRESSION, ScenarioRegressionRequestDTO.class));
        assertValid(fromJson(ScenarioExamples.REGRESSION_ANSWER, ScenarioBatchRunDTO.class));
        assertEquals(Set.of("runId"), violatedFields(new ScenarioGoldenDTO(null)));
        assertEquals(Set.of("revision", "tolerance"), violatedFields(new ScenarioRegressionRequestDTO("OLD", -1.0)));
        assertEquals(Set.of("tolerance"),
                violatedFields(new ScenarioRegressionRequestDTO(null, Double.POSITIVE_INFINITY)));
    }

    @Test
    void theExamplesOfTheRunsAreValid() throws Exception {
        assertValid(fromJson(ScenarioExamples.RUN_FIXED, ScenarioRunRequestDTO.class));
        assertEquals("LATEST", fromJson(ScenarioExamples.RUN_LATEST, ScenarioRunRequestDTO.class).revision());
        assertValid(fromJson(ScenarioExamples.RUN_JOB, JobDTO.class));
        assertValid(fromJson(ScenarioExamples.RUN_MANY, ScenarioBatchRunRequestDTO.class));
        assertValid(fromJson(ScenarioExamples.RUN_MANY_ANSWER, ScenarioBatchRunDTO.class));
        JsonNode runs = mapper().readTree(ScenarioExamples.RUNS).get("items");
        assertEquals(2, runs.size());
        for (JsonNode run : runs) {
            assertValid(fromJson(run.toString(), ScenarioRunDTO.class));
        }
    }

    private static ScenarioDTO scenario(String json) {
        ScenarioDTO scenario = fromJson(json, ScenarioDTO.class);
        assertValid(scenario);
        return scenario;
    }
}
