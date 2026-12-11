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
package com.merlab.stackflow.contract.stack;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Response of {@code POST /stack/evaluate}: the stack after the whole expression ran, bottom first (the last
 * element is the top).
 *
 * <p>Example: {@code {"stack":[{"type":"SCALAR","value":7.0}]}}</p>
 *
 * @param stack resulting stack, bottom first; empty if nothing is left
 * @param plots the signals that the operation {@code plot} was asked to show, with {@code title} in their {@code meta};
 *              the client draws them (DA-010). Missing if there is none
 * @param saved references to the signals that the operation {@code save} has stored, such as {@code signal:12}. Missing if
 *              there is none
 */
public record RpnResultDTO(
        @NotNull List<@NotNull @Valid StackElementDTO> stack,
        List<@NotNull @Valid StackElementDTO> plots,
        List<@NotNull String> saved) {

    /** Nothing shown and nothing saved. */
    public RpnResultDTO(List<StackElementDTO> stack) {
        this(stack, null, null);
    }

    /** The top of the stack, or {@code null} if it is empty. */
    public StackElementDTO top() {
        return stack == null || stack.isEmpty() ? null : stack.get(stack.size() - 1);
    }
}
