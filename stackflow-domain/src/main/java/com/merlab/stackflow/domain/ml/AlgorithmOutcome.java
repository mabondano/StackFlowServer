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
package com.merlab.stackflow.domain.ml;

import com.merlab.stackflow.domain.stack.StackElement;
import java.util.List;
import java.util.Map;

/**
 * What came out of an {@link AlgorithmRun}: only numbers, texts, lists and maps (DA-010).
 *
 * @param results one for each action, in the same order
 * @param state   what can be read from the algorithm at the end, such as the centroids; empty if there is nothing
 * @param toSave  the signals that a {@code SignalManager} was asked to save, in that order; whoever runs it stores them
 */
public record AlgorithmOutcome(List<ActionResult> results, Map<String, Object> state, List<StackElement> toSave) {

    /**
     * Result of one action.
     *
     * @param name   the action
     * @param value  what it gave back; {@code null} if nothing, or if it was the algorithm itself
     * @param errors mean squared error of the training data after each part of the training; {@code null} if not asked for
     */
    public record ActionResult(String name, Object value, List<Double> errors) {
    }

    public AlgorithmOutcome {
        results = List.copyOf(results);
        toSave = List.copyOf(toSave);
    }

    /** Nothing to save. */
    public AlgorithmOutcome(List<ActionResult> results, Map<String, Object> state) {
        this(results, state, List.of());
    }
}
