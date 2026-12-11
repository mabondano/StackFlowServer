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
package com.merlab.stackflow.domain.stack;

import java.util.List;

/**
 * What an RPN expression leaves (E2.3).
 *
 * @param stack the stack at the end, bottom first
 * @param plots the signals that {@code plot} was asked to show, in that order, with {@code title} in their {@code meta};
 *              the server does not draw them (DA-010)
 * @param saved references to the signals that {@code save} has stored, such as {@code signal:12}, in that order
 */
public record RpnResult(List<StackElement> stack, List<StackElement> plots, List<String> saved) {

    public RpnResult {
        stack = List.copyOf(stack);
        plots = List.copyOf(plots);
        saved = List.copyOf(saved);
    }

    /** Nothing saved. */
    public RpnResult(List<StackElement> stack, List<StackElement> plots) {
        this(stack, plots, List.of());
    }
}
