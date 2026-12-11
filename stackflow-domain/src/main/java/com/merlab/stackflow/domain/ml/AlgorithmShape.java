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

import java.util.List;

/**
 * What an algorithm of MerLabCore asks for (E4.7), read from its class.
 *
 * @param create  the ways to create it; empty if its functions are called directly
 * @param actions what can be called
 */
public record AlgorithmShape(List<Call> create, List<Call> actions) {

    /**
     * Something that can be called.
     *
     * @param name          {@code new} for the constructor, otherwise the name of the method
     * @param inputs        what it receives
     * @param trainerInputs what the class that trains needs itself; usually empty
     */
    public record Call(String name, List<Input> inputs, List<Input> trainerInputs) {

        public Call {
            inputs = List.copyOf(inputs);
            trainerInputs = List.copyOf(trainerInputs);
        }

        /** Without a trainer. */
        public Call(String name, List<Input> inputs) {
            this(name, inputs, List.of());
        }
    }

    /**
     * One value.
     *
     * @param name its name in the request
     * @param type how to write it, such as {@code integer} or {@code list of signals}
     */
    public record Input(String name, String type) {
    }

    public AlgorithmShape {
        create = List.copyOf(create);
        actions = List.copyOf(actions);
    }
}
