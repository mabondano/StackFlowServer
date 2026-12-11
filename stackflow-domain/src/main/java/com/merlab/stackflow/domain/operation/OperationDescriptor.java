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
package com.merlab.stackflow.domain.operation;

import java.util.Objects;

/**
 * Describes one operation of the server: an RPN operation or an algorithm (DISENO_REVISION_3 §5, step E1.4).
 *
 * @param token       what is written to use it, such as {@code fft} or {@code +}; no spaces
 * @param name        readable name
 * @param category    group used for filtering, such as {@code Filter}
 * @param arity       number of stack elements it takes
 * @param description what it does; may be {@code null}
 * @param example     how to write it, such as {@code sig1 2 dec}; may be {@code null}
 * @param source      where it comes from
 * @param sideEffects whether it also does something outside the stack (draws, stores)
 */
public record OperationDescriptor(String token, String name, String category, int arity, String description,
        String example, OperationSource source, boolean sideEffects) {

    public OperationDescriptor {
        Objects.requireNonNull(token, "token");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(source, "source");
        if (token.isEmpty() || token.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("a token has no spaces: '" + token + "'");
        }
        if (arity < 0) {
            throw new IllegalArgumentException("arity must not be negative: " + arity);
        }
    }
}
