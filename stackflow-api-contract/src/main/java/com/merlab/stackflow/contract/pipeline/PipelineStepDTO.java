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
 * One step of the pipeline of a project (DISENO_GSM §2, table {@code pipeline_steps}).
 *
 * <p>What {@code operation} means depends on {@code kind}:</p>
 * <ul>
 *   <li>{@code LOAD}: the data to push, as a ref ({@code signal:12}, {@code dataset:3}, {@code file:7});</li>
 *   <li>{@code RPN}: an operation of {@code GET /operations}, such as {@code fft}, or a short RPN expression, such as
 *       {@code 3 movavg}. The names of the configuration are its variables: with {@code "config":{"cutoff":0.2}},
 *       {@code cutoff lpf} calculates {@code 0.2 lpf};</li>
 *   <li>{@code ALGORITHM}: the id of an algorithm of {@code GET /ml/algorithms}; {@code params} has the fields
 *       {@code params}, {@code create} and {@code actions} of {@code POST /ml/algorithms/{id}/runs}. There,
 *       {@code "$k"} is the value {@code k} of the configuration and {@code "$stack"} the top of the stack
 *       ({@code "$stack.inputs"} and {@code "$stack.targets"}, if it is a dataset). Its optional field {@code output}
 *       says which result goes on the stack, such as {@code state.labels};</li>
 *   <li>{@code SAVE}: where to store the top of the stack, such as {@code signal:spectrum} or {@code dataset};</li>
 *   <li>{@code MERLYNIX}: a program of the language Merlynix in {@code params.code}; {@code operation} is only a name for
 *       it. Its {@code input} comes from the top of the stack, its {@code param} from the configuration, and its
 *       {@code output} goes on the stack.</li>
 * </ul>
 *
 * <p>The contract checks the shape; the server checks operations, algorithms and refs when the pipeline is saved.</p>
 *
 * <p>Example: {@code {"kind":"RPN","operation":"cutoff lpf"}}</p>
 *
 * @param kind      {@code LOAD}, {@code RPN}, {@code ALGORITHM}, {@code SAVE} or {@code MERLYNIX}
 * @param operation what the step runs or uses, see above; at most 100 characters
 * @param params    named options of the step; optional
 */
public record PipelineStepDTO(
        @NotBlank @Pattern(regexp = "LOAD|RPN|ALGORITHM|SAVE|MERLYNIX") String kind,
        @NotBlank @Size(max = 100) String operation,
        Map<String, Object> params) {

    /** A step without params. */
    public static PipelineStepDTO of(String kind, String operation) {
        return new PipelineStepDTO(kind, operation, null);
    }
}
