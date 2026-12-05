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
package com.merlab.stackflow.contract.model;

import com.merlab.stackflow.contract.stack.StackElementDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Body of {@code POST /models/{id}/predict}: runs the model on some inputs and answers at once with a
 * {@link PredictResultDTO}. For large data, pass refs ({@code signal:12}) instead of inline values. A slow
 * prediction can instead run as an {@code ML_PREDICT} job (H2.3): the answer is then {@code 202} with the job,
 * and its result is the same {@link PredictResultDTO}.
 *
 * <p>A {@code MERLABCORE} model predicts on this server; a {@code MODELFORGE} model is called through its
 * remote API (503 {@code ENGINE_NOT_INSTALLED} without the {@code modelforge} profile). A model that has never
 * been trained gives 409.</p>
 *
 * <p>Example: {@code {"inputs":[{"type":"VECTOR","value":[1.0841,0.012,0.32]}]}}</p>
 *
 * @param inputs  inputs, bottom of the stack first, 1 to {@value #MAX_INPUTS}
 * @param version model version to use; optional, the latest when missing
 */
public record PredictRequestDTO(
        @NotEmpty @Size(max = MAX_INPUTS) List<@NotNull @Valid StackElementDTO> inputs,
        @Min(1) Integer version) {

    /** Most inputs in one request (as in {@code OperationExecuteDTO}). */
    public static final int MAX_INPUTS = 64;

    /** A request for the latest version. */
    public static PredictRequestDTO of(StackElementDTO... inputs) {
        return new PredictRequestDTO(List.of(inputs), null);
    }
}
