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

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * A pipeline: {@code LOAD → RPN / ALGORITHM steps → SAVE} ({@code /pipelines}, {@code PipelineDefinition} of
 * DISENO_REVISION_2 §5). It runs as a job with {@code POST /pipelines/{id}/execute}.
 *
 * <p>Used in requests and responses. {@code POST /pipelines} and {@code PUT /pipelines/{id}} read
 * {@code name}, {@code projectId} and {@code steps}; each save of the steps creates a new version, and
 * {@code version} (response only) is the version in use. The steps must start with a {@code LOAD}
 * ({@link LoadFirst}).</p>
 *
 * <p>Example: {@code {"id":9,"name":"audio spectrum","projectId":4,"steps":[{"kind":"LOAD","operation":"signal:12"},
 * {"kind":"RPN","operation":"norm"},{"kind":"RPN","operation":"lp","params":{"cutoff":8000}},
 * {"kind":"RPN","operation":"fft"},{"kind":"SAVE","operation":"signal"}],"version":3}}</p>
 *
 * @param id        pipeline id; {@code null} in a request
 * @param name      pipeline name, at most 150 characters
 * @param projectId project it belongs to; optional
 * @param steps     steps in order, 1 to {@value #MAX_STEPS}, the first a {@code LOAD}
 * @param version   version in use; only in responses
 */
@LoadFirst
public record PipelineDTO(
        @Positive Long id,
        @NotBlank @Size(max = 150) String name,
        @Positive Long projectId,
        @NotEmpty @Size(max = MAX_STEPS) List<@NotNull @Valid PipelineStepDTO> steps,
        @Min(1) Integer version) {

    /** Most steps one pipeline may have. */
    public static final int MAX_STEPS = 200;

    /** A request body with only the fields a client sets. */
    public static PipelineDTO request(String name, Long projectId, List<PipelineStepDTO> steps) {
        return new PipelineDTO(null, name, projectId, steps, null);
    }
}
