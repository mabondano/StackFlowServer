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
package com.merlab.stackflow.ports;

import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.List;
import java.util.Map;

/** What a Merlynix program calculates with: the operations of the stack, the algorithms and the models (N2.1). */
public interface MerlynixEngine {

    /**
     * One call of a model, such as {@code forecast(horizon: 5)}.
     *
     * @param arguments by name: numbers, texts, yes or no, lists and tables; when a program is only checked, the values are
     *                  {@code null}
     */
    record Call(String action, Map<String, Object> arguments) {
    }

    /** An operation of the stack, or {@code null} if there is none. */
    OperationDescriptor operation(String word);

    /**
     * @param words  an RPN expression
     * @param values what the names in it stand for
     * @return what lies on the stack at the end, bottom first
     */
    List<StackElement> calculate(List<String> words, Map<String, StackElement> values);

    /**
     * @param model an algorithm such as {@code com.merlab.signals.ml.Arima110Processor}, or {@code model:4}
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException if there is no such model
     */
    void checkModel(String model);

    /** @throws com.merlab.stackflow.domain.error.ValidationFailedException if the model has no such calls */
    void checkCalls(String model, List<Call> calls);

    /** @return the result of the last call */
    StackElement runModel(String model, List<Call> calls);

    /** Asked before each instruction; {@code true} ends the program without an error. */
    default boolean isStopped() {
        return false;
    }
}
