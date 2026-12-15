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
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * The pipeline of a project: its program, as a list of steps ({@code /projects/{id}/pipeline}, DISENO_GSM §2). A project
 * has one pipeline, so it has no id and no name of its own.
 *
 * <p>Used in requests and responses. {@code PUT /projects/{id}/pipeline} reads only {@code steps} and saves them as the
 * next version, which is then in use. The list may be empty: a program grows step by step. The data usually comes from
 * who runs it, such as a scenario, so it does not have to start with a {@code LOAD}.</p>
 *
 * <p>Each item of {@code GET /projects/{id}/pipeline/versions} has the same shape. A version never changes.</p>
 *
 * <p>Example: {@code {"projectId":4,"version":3,"current":true,"steps":[{"kind":"RPN","operation":"norm"},
 * {"kind":"RPN","operation":"cutoff lpf"},{"kind":"RPN","operation":"fft"}],"createdBy":1,
 * "createdAt":"2026-12-15T12:00:00Z"}}</p>
 *
 * @param projectId the project; only in responses
 * @param version   version number, from 1; only in responses, {@code null} if the project has no pipeline yet
 * @param current   whether this is the version in use; only in responses
 * @param steps     steps in order, 0 to {@value #MAX_STEPS}
 * @param createdBy who saved this version; only in responses, {@code null} if that user was deleted
 * @param createdAt when it was saved (ISO-8601); only in responses
 */
public record PipelineDTO(
        @Positive Long projectId,
        @Min(1) Integer version,
        Boolean current,
        @NotNull @Size(max = MAX_STEPS) List<@NotNull @Valid PipelineStepDTO> steps,
        @Positive Long createdBy,
        String createdAt) {

    /** Most steps one pipeline may have. */
    public static final int MAX_STEPS = 200;

    /** A request body with only the field a client sets. */
    public static PipelineDTO request(List<PipelineStepDTO> steps) {
        return new PipelineDTO(null, null, null, steps, null, null);
    }
}
