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
 * element is the top). Large results come back as a {@code ref}, small ones inline.
 *
 * <p>Example: {@code {"stack":[{"type":"COMPLEX_VECTOR","ref":"signal:32"}]}}</p>
 *
 * @param stack resulting stack, bottom first; empty if nothing is left
 */
public record RpnResultDTO(
        @NotNull List<@NotNull @Valid StackElementDTO> stack) {

    /** The top of the stack, or {@code null} if it is empty. */
    public StackElementDTO top() {
        return stack == null || stack.isEmpty() ? null : stack.get(stack.size() - 1);
    }
}
