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

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link PipelineVersionDTO}, {@link CurrentVersionDTO} and {@link BatchConfigDTO}. */
class PipelineVersionDTOTest {

    private static final List<PipelineStepDTO> STEPS =
            List.of(PipelineStepDTO.of("LOAD", "signal:12"), PipelineStepDTO.of("RPN", "fft"));

    @Test
    void versionReadsTheDocumentedJson() {
        PipelineVersionDTO version = new PipelineVersionDTO(9L, 2, STEPS, false, "2026-12-05T12:00:00Z");
        String json = "{\"pipelineId\":9,\"version\":2,\"steps\":[{\"kind\":\"LOAD\",\"operation\":\"signal:12\"},"
                + "{\"kind\":\"RPN\",\"operation\":\"fft\"}],\"current\":false,\"createdAt\":\"2026-12-05T12:00:00Z\"}";
        assertEquals(version, fromJson(json, PipelineVersionDTO.class));
        assertEquals(json, toJson(version));
        assertValid(version);
        PipelineVersionDTO current = new PipelineVersionDTO(9L, 3, STEPS, true, "2026-12-05T13:00:00Z");
        assertEquals(current, roundTrip(current, PipelineVersionDTO.class));
    }

    @Test
    void versionFieldsAreChecked() {
        assertEquals(Set.of("pipelineId", "version", "steps"),
                violatedFields(new PipelineVersionDTO(null, 0, List.of(), false, null)));
        assertEquals(Set.of("steps[0].kind"), violatedFields(new PipelineVersionDTO(9L, 1,
                List.of(PipelineStepDTO.of("SCRIPT", "x")), false, null)));
    }

    @Test
    void currentVersionRequestAndResponse() {
        CurrentVersionDTO request = fromJson("{\"version\":2}", CurrentVersionDTO.class);
        assertEquals(CurrentVersionDTO.of(2), request);
        assertValid(request);
        CurrentVersionDTO response = new CurrentVersionDTO(9L, 2);
        assertEquals("{\"pipelineId\":9,\"version\":2}", toJson(response));
        assertEquals(response, roundTrip(response, CurrentVersionDTO.class));
        assertEquals(Set.of("version"), violatedFields(fromJson("{}", CurrentVersionDTO.class)));
        assertEquals(Set.of("pipelineId", "version"), violatedFields(new CurrentVersionDTO(0L, 0)));
    }

    @Test
    void batchConfigRoundTripsAndHasDefaults() {
        BatchConfigDTO config = fromJson("{\"chunkSize\":65536,\"parallelism\":4}", BatchConfigDTO.class);
        assertEquals(new BatchConfigDTO(65_536, 4), config);
        assertEquals(config, roundTrip(config, BatchConfigDTO.class));
        assertEquals("{\"chunkSize\":65536,\"parallelism\":4}", toJson(config));
        assertValid(config);
        assertEquals(65_536, config.chunkSizeOrDefault());
        assertEquals(4, config.parallelismOrDefault());
        BatchConfigDTO empty = fromJson("{}", BatchConfigDTO.class);
        assertValid(empty);
        assertEquals(BatchConfigDTO.DEFAULT_CHUNK_SIZE, empty.chunkSizeOrDefault());
        assertEquals(BatchConfigDTO.DEFAULT_PARALLELISM, empty.parallelismOrDefault());
        assertEquals("{}", toJson(empty));
    }

    @Test
    void batchConfigLimitsAreChecked() {
        assertEquals(Set.of("chunkSize", "parallelism"), violatedFields(new BatchConfigDTO(0, 0)));
        assertEquals(Set.of("chunkSize", "parallelism"), violatedFields(new BatchConfigDTO(
                BatchConfigDTO.MAX_CHUNK_SIZE + 1, BatchConfigDTO.MAX_PARALLELISM + 1)));
        assertValid(new BatchConfigDTO(BatchConfigDTO.MAX_CHUNK_SIZE, BatchConfigDTO.MAX_PARALLELISM));
    }
}
