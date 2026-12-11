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
package com.merlab.stackflow.contract.operation;

import com.merlab.stackflow.contract.stack.StackElementDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

/**
 * Body of {@code POST /operations/{token}/execute}: runs one operation on its own, without a stack session
 * (DISENO_REVISION_2 §12).
 *
 * <p>{@code inputs} are pushed in order (the last one is the top of the stack) and the operation is applied
 * once. The number of inputs must match the operation's {@code arity}; the server checks it and answers 400
 * otherwise. Operations with side effects run like the others (DA-008).</p>
 *
 * <p>Example ({@code POST /operations/movavg/execute}):
 * {@code {"inputs":[{"type":"SIGNAL","value":[1,2,3,4]},{"type":"SCALAR","value":2}]}}</p>
 *
 * @param inputs stack elements to work on, bottom first; at most {@value #MAX_INPUTS}
 * @param params named options, for operations that have some; those of MerLabCore have none, a window size is an input
 */
public record OperationExecuteDTO(
        @NotNull @Size(max = MAX_INPUTS) List<@NotNull @Valid StackElementDTO> inputs,
        Map<String, Object> params) {

    /** Most inputs one call may send. */
    public static final int MAX_INPUTS = 64;
}
