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
package com.merlab.stackflow.contract.usecase;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

/**
 * One step of a use case, an item of {@link MerLabUseCaseDTO#steps()} (DA-016, DISENO_GSM §7). The steps run one after the
 * other. What it has depends on {@code kind}:
 * <ul>
 *   <li>{@code SCENARIO}: the {@code id} of a scenario. It runs with its own data and configuration, so it has no
 *       {@code input};</li>
 *   <li>{@code PROJECT}: the {@code id} of a project, whose pipeline runs on the results of {@code input};</li>
 *   <li>{@code RPN}, {@code ALGORITHM}, {@code SAVE} and {@code MERLYNIX}: {@code operation} and {@code params} as in a step of a
 *       pipeline, on the results of {@code input};</li>
 *   <li>{@code COMPARE}: the names of two earlier steps in {@code input}, and how far two equal numbers may be apart in
 *       {@code params.tolerance}. It gives nothing that a later step could use.</li>
 * </ul>
 *
 * <p>Example: {@code {"name":"difference","kind":"RPN","input":["fast","slow"],"operation":"-"}}</p>
 *
 * @param name            unique in the use case, at most 100 characters; later steps use the result under this name
 * @param kind            what it does, see above
 * @param id              the scenario or the project
 * @param pipelineVersion fixed version of the pipeline of the project; without it, the version in use now
 * @param input           names of earlier steps; their results go on the stack in this order; optional
 * @param operation       what it runs or uses, at most 100 characters
 * @param params          named options; optional
 */
public record UseCaseStepDTO(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Pattern(regexp = "SCENARIO|PROJECT|RPN|ALGORITHM|SAVE|MERLYNIX|COMPARE") String kind,
        @Positive Long id,
        @Min(1) Integer pipelineVersion,
        @Size(max = MerLabUseCaseDTO.MAX_PARTS) List<@NotBlank String> input,
        @Size(min = 1, max = 100) String operation,
        Map<String, Object> params) {
}
