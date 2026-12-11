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
import java.util.Map;
import java.util.Objects;

/**
 * What to do with an algorithm of MerLabCore (E4.6, DA-012): create it, then call its methods one after the other. The
 * names of all values are the ones of the Java code.
 *
 * @param algorithm full name of the class
 * @param create    a static method that creates it, such as {@code randomModel}; {@code null} for the constructor
 * @param params    values of the constructor or of {@code create}; {@code null} if there is nothing to create
 * @param actions   what to call, in this order
 */
public record AlgorithmRun(String algorithm, String create, Map<String, Object> params, List<Action> actions) {

    /**
     * One call.
     *
     * @param name          name of the method, such as {@code fit}
     * @param data          its arguments by name
     * @param trainer       name of the class that trains, for an algorithm that has no {@code train} of its own;
     *                      {@code null} for the usual one
     * @param trainerParams values of the constructor of the trainer; {@code null} if it needs none
     * @param errorEvery    {@code null}, or measure the error each time after so many epochs
     */
    public record Action(String name, Map<String, Object> data, String trainer, Map<String, Object> trainerParams,
            Integer errorEvery) {

        public Action {
            Objects.requireNonNull(name, "name");
            data = data == null ? Map.of() : data;
        }

        /** A plain call. */
        public static Action of(String name, Map<String, Object> data) {
            return new Action(name, data, null, null, null);
        }
    }

    public AlgorithmRun {
        Objects.requireNonNull(algorithm, "algorithm");
        actions = List.copyOf(actions);
    }
}
