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

import com.merlab.stackflow.contract.stack.StackElementDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;
import java.util.Map;

/**
 * Result of an {@code ML_PIPELINE} job, in {@code GET /jobs/{jobId}/result} (DISENO_GSM §6). Response only. It stays in
 * the job: there is no scenario and no entry in any history.
 *
 * <p>Example: {@code {"projectId":4,"pipelineVersion":3,"config":{"cutoff":0.2},"data":[{"ref":"signal:12",
 * "sha256":"9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08"}],"outputs":[{"type":"SIGNAL",
 * "value":[0.5,0.6]}],"metrics":{},"saved":["signal:40"]}}</p>
 *
 * @param projectId       project of the pipeline
 * @param pipelineVersion version that ran
 * @param config          configuration of the run
 * @param data            the data it used, with fingerprints
 * @param outputs         final stack, bottom first
 * @param metrics         named numbers given by the algorithms
 * @param saved           references created by the {@code SAVE} steps, in order
 */
public record PipelineRunResultDTO(
        @NotNull @Positive Long projectId,
        @NotNull @Min(1) Integer pipelineVersion,
        Map<String, Object> config,
        @NotNull List<@NotNull @Valid RunDataDTO> data,
        @NotNull List<@NotNull @Valid StackElementDTO> outputs,
        @NotNull Map<String, Double> metrics,
        @NotNull List<String> saved) {
}
