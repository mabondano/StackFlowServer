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

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Map;

/**
 * One step of a pipeline ({@code PipelineStep} of DISENO_REVISION_2 §5, table {@code pipeline_steps}).
 *
 * <p>What {@code operation} means depends on {@code kind}:</p>
 * <ul>
 *   <li>{@code LOAD}: the data to push, as a ref ({@code signal:12}, {@code dataset:3}, {@code file:7});</li>
 *   <li>{@code RPN}: an operation token of the registry ({@code GET /operations}), e.g. {@code fft};</li>
 *   <li>{@code ALGORITHM}: an algorithm id of the catalog ({@code GET /ml/algorithms}), e.g. {@code kmeans};</li>
 *   <li>{@code SAVE}: where to store the top of the stack, e.g. {@code signal} or {@code dataset}.</li>
 * </ul>
 * <p>The contract checks the shape; the server checks that tokens, ids and refs exist when the pipeline is
 * saved (400 otherwise).</p>
 *
 * <p>Example: {@code {"kind":"RPN","operation":"lp","params":{"cutoff":8000}}}</p>
 *
 * @param kind      {@code LOAD}, {@code RPN}, {@code ALGORITHM} or {@code SAVE}
 * @param operation what the step runs or uses, see above; at most 100 characters
 * @param params    named options of the step; optional
 */
public record PipelineStepDTO(
        @NotBlank @Pattern(regexp = "LOAD|RPN|ALGORITHM|SAVE") String kind,
        @NotBlank @Size(max = 100) String operation,
        Map<String, Object> params) {

    /** A step without params. */
    public static PipelineStepDTO of(String kind, String operation) {
        return new PipelineStepDTO(kind, operation, null);
    }
}
