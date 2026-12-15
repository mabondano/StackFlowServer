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
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link PipelineStepDTO} and {@link PipelineDTO} (DISENO_GSM §2). */
class PipelineDTOTest {

    private static final PipelineStepDTO NORM = PipelineStepDTO.of("RPN", "norm");

    private static PipelineDTO audioSpectrum() {
        return new PipelineDTO(4L, 3, true,
                List.of(NORM, PipelineStepDTO.of("RPN", "cutoff lpf"), PipelineStepDTO.of("RPN", "fft")), 1L,
                "2026-12-15T12:00:00Z");
    }

    @Test
    void readsTheDocumentedJsonShape() {
        String json = "{\"projectId\":4,\"version\":3,\"current\":true,\"steps\":["
                + "{\"kind\":\"RPN\",\"operation\":\"norm\"},{\"kind\":\"RPN\",\"operation\":\"cutoff lpf\"},"
                + "{\"kind\":\"RPN\",\"operation\":\"fft\"}],\"createdBy\":1,\"createdAt\":\"2026-12-15T12:00:00Z\"}";
        assertEquals(audioSpectrum(), fromJson(json, PipelineDTO.class));
        assertEquals(json, toJson(audioSpectrum()));
        assertValid(audioSpectrum());
    }

    @Test
    void requestWithEveryKindRoundTrips() {
        PipelineDTO clusters = PipelineDTO.request(List.of(
                PipelineStepDTO.of("LOAD", "dataset:3"),
                new PipelineStepDTO("ALGORITHM", "com.merlab.signals.ml.KMeansProcessor2", Map.of(
                        "params", Map.of("k", "$k", "maxIters", 100, "seed", 42),
                        "actions", List.of(Map.of("name", "fit", "data", Map.of("inputs", "$stack.inputs"))),
                        "output", "state.labels")),
                PipelineStepDTO.of("RPN", "3 movavg"),
                PipelineStepDTO.of("SAVE", "signal:labels")));
        assertEquals(clusters, roundTrip(clusters, PipelineDTO.class));
        assertValid(clusters);
    }

    /** DA-015: a project may start empty, and the data comes from the scenario. */
    @Test
    void itMayBeEmptyAndNeedsNoLoad() {
        PipelineDTO empty = new PipelineDTO(4L, null, null, List.of(), null, null);
        assertEquals("{\"projectId\":4,\"steps\":[]}", toJson(empty));
        assertValid(empty);
        assertValid(PipelineDTO.request(List.of(NORM)));
        assertEquals(Set.of("steps"), violatedFields(PipelineDTO.request(null)));
    }

    @Test
    void stepsAreLimitedAndValidatedInCascade() {
        assertValid(PipelineDTO.request(Collections.nCopies(PipelineDTO.MAX_STEPS, NORM)));
        assertEquals(Set.of("steps"),
                violatedFields(PipelineDTO.request(Collections.nCopies(PipelineDTO.MAX_STEPS + 1, NORM))));
        assertEquals(Set.of("steps[1].kind", "steps[2].operation"), violatedFields(PipelineDTO.request(
                List.of(NORM, PipelineStepDTO.of("SCRIPT", "x"), PipelineStepDTO.of("RPN", "")))));
    }

    @Test
    void fieldsAreChecked() {
        assertEquals(Set.of("projectId", "version", "createdBy"),
                violatedFields(new PipelineDTO(0L, 0, false, List.of(NORM), -1L, null)));
        assertEquals(Set.of("operation"), violatedFields(PipelineStepDTO.of("RPN", "o".repeat(101))));
    }
}
