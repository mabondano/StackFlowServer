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
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.List;

/**
 * Response of {@code POST /models/{id}/predict}.
 *
 * <p>{@code modelVersion} says which training produced the answer, so a result can be traced back.
 * {@code latencyMs} is the time the prediction took on the server, including the remote call for ModelForge.</p>
 *
 * <p>Example: {@code {"modelId":2,"modelVersion":3,"outputs":[{"type":"SCALAR","value":1}],"latencyMs":4}}</p>
 *
 * @param modelId      model used
 * @param modelVersion version used, from 1
 * @param outputs      one for each input, in the same order
 * @param latencyMs    time the prediction took, in milliseconds
 */
public record PredictResultDTO(
        @NotNull @Positive Long modelId,
        @NotNull @Min(1) Integer modelVersion,
        @NotNull List<@NotNull @Valid StackElementDTO> outputs,
        @PositiveOrZero long latencyMs) {

    /** The last output (top of the stack), or {@code null} if there is none. */
    public StackElementDTO top() {
        return outputs == null || outputs.isEmpty() ? null : outputs.get(outputs.size() - 1);
    }
}
