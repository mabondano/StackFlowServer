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
package com.merlab.stackflow.rpn;

import com.merlab.stackflow.domain.stack.StackElement;
import java.time.Instant;
import java.util.List;

/**
 * A session at one moment (E2.4).
 *
 * @param elements  the stack, bottom first
 * @param expiresAt when the session ends if nobody uses it
 */
public record StackState(String id, int maxDepth, List<StackElement> elements, Instant expiresAt) {

    /** The element on top; {@code null} if the stack is empty. */
    public StackElement top() {
        return elements.isEmpty() ? null : elements.get(elements.size() - 1);
    }
}
