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
package com.merlab.stackflow.contract.pipeline;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violations;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link PipelineStepDTO}, {@link PipelineDTO} and the {@link LoadFirst} rule. */
class PipelineDTOTest {

    private static final PipelineStepDTO LOAD = PipelineStepDTO.of("LOAD", "signal:12");

    private static PipelineDTO audioSpectrum() {
        return new PipelineDTO(9L, "audio spectrum", 4L, List.of(LOAD, PipelineStepDTO.of("RPN", "norm"),
                new PipelineStepDTO("RPN", "lp", Map.of("cutoff", 8000)), PipelineStepDTO.of("RPN", "fft"),
                PipelineStepDTO.of("SAVE", "signal")), 3);
    }

    @Test
    void readsTheDocumentedJsonShape() {
        String json = "{\"id\":9,\"name\":\"audio spectrum\",\"projectId\":4,\"steps\":["
                + "{\"kind\":\"LOAD\",\"operation\":\"signal:12\"},{\"kind\":\"RPN\",\"operation\":\"norm\"},"
                + "{\"kind\":\"RPN\",\"operation\":\"lp\",\"params\":{\"cutoff\":8000}},"
                + "{\"kind\":\"RPN\",\"operation\":\"fft\"},{\"kind\":\"SAVE\",\"operation\":\"signal\"}],\"version\":3}";
        assertEquals(audioSpectrum(), fromJson(json, PipelineDTO.class));
        assertEquals(json, toJson(audioSpectrum()));
        assertValid(audioSpectrum());
    }

    @Test
    void requestWithEveryKindRoundTrips() {
        PipelineDTO trading = PipelineDTO.request("EURUSD clusters", null, List.of(
                PipelineStepDTO.of("LOAD", "dataset:3"),
                new PipelineStepDTO("ALGORITHM", "kmeans", Map.of("k", 3)),
                PipelineStepDTO.of("SAVE", "dataset")));
        assertEquals(trading, roundTrip(trading, PipelineDTO.class));
        assertValid(trading);
        assertValid(PipelineDTO.request("only load", null, List.of(LOAD)));
    }

    @Test
    void atLeastOneStepIsRequired() {
        assertEquals(Set.of("steps"), violatedFields(PipelineDTO.request("p", null, List.of())));
        assertEquals(Set.of("steps"), violatedFields(PipelineDTO.request("p", null, null)));
    }

    @Test
    void firstStepMustBeALoad() {
        PipelineDTO startsWithRpn = PipelineDTO.request("p", null, List.of(PipelineStepDTO.of("RPN", "fft"), LOAD));
        assertEquals(Set.of("steps"), violatedFields(startsWithRpn));
        assertEquals("the first step must be a LOAD", violations(startsWithRpn).iterator().next().getMessage());
        assertEquals(Set.of("steps"), violatedFields(PipelineDTO.request("p", null,
                List.of(PipelineStepDTO.of("SAVE", "signal")))));
    }

    @Test
    void stepsAreLimitedAndValidatedInCascade() {
        List<PipelineStepDTO> tooMany = new java.util.ArrayList<>(List.of(LOAD));
        tooMany.addAll(Collections.nCopies(PipelineDTO.MAX_STEPS, PipelineStepDTO.of("RPN", "abs")));
        assertEquals(Set.of("steps"), violatedFields(PipelineDTO.request("p", null, tooMany)));
        assertEquals(Set.of("steps[1].kind", "steps[2].operation"), violatedFields(PipelineDTO.request("p", null,
                List.of(LOAD, PipelineStepDTO.of("SCRIPT", "x"), PipelineStepDTO.of("RPN", "")))));
    }

    @Test
    void pipelineFieldsAreChecked() {
        assertEquals(Set.of("id", "name", "projectId", "version"),
                violatedFields(new PipelineDTO(0L, " ", -1L, List.of(LOAD), 0)));
        assertEquals(Set.of("operation"), violatedFields(PipelineStepDTO.of("RPN", "o".repeat(101))));
    }
}
