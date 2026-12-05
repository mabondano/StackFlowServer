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
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * One saved version of a pipeline's steps ({@code GET /pipelines/{id}/versions}). Response only.
 *
 * <p>Each save of the steps ({@code POST /pipelines}, {@code PUT /pipelines/{id}} or
 * {@code POST /pipelines/{id}/steps}) creates the next version, numbered from 1. Versions are never changed;
 * {@link CurrentVersionDTO} says which one runs.</p>
 *
 * <p>Example: {@code {"pipelineId":9,"version":2,"steps":[{"kind":"LOAD","operation":"signal:12"},
 * {"kind":"RPN","operation":"fft"}],"current":false,"createdAt":"2026-12-05T12:00:00Z"}}</p>
 *
 * @param pipelineId pipeline the version belongs to
 * @param version    version number, from 1
 * @param steps      the steps of this version, 1 to {@value PipelineDTO#MAX_STEPS}
 * @param current    whether this is the version in use
 * @param createdAt  when it was saved (ISO-8601)
 */
public record PipelineVersionDTO(
        @NotNull @Positive Long pipelineId,
        @NotNull @Min(1) Integer version,
        @NotEmpty @Size(max = PipelineDTO.MAX_STEPS) List<@NotNull @Valid PipelineStepDTO> steps,
        boolean current,
        String createdAt) {
}
