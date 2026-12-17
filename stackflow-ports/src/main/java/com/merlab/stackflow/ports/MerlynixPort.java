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

import com.merlab.stackflow.domain.merlynix.ProgramResult;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.List;
import java.util.Map;

/** The language Merlynix (N2.1, DA-029). It reads programs and decides; {@link MerlynixEngine} calculates. */
public interface MerlynixPort {

    /** Most characters of a program. */
    int MAX_CODE = 50_000;

    /** Most rounds of all the loops of a program together. */
    int MAX_ROUNDS = 10_000;

    /** Most instructions and calls of one run: functions that call others many times must end too. */
    int MAX_INSTRUCTIONS = 1_000_000;

    /**
     * Reads a program and checks it without calculating.
     *
     * @param engine knows the operations and the models
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) with one detail per problem, with its line
     *         and column
     */
    MerlynixProgram parse(String code, MerlynixEngine engine);

    /**
     * Runs the {@code pipeline} of a program.
     *
     * @param inputs one for each name of {@code input}, in that order
     * @param config values for its {@code param} lines; other names do not matter
     * @return nothing if {@link MerlynixEngine#isStopped()} has ended it
     * @throws com.merlab.stackflow.domain.error.ProgramFailedException with the line
     */
    ProgramResult run(MerlynixProgram program, List<StackElement> inputs, Map<String, StackElement> config,
            MerlynixEngine engine);

    /**
     * Calls one {@code function} of a program.
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException if it has no such function
     */
    StackElement call(MerlynixProgram program, String function, List<StackElement> arguments, MerlynixEngine engine);
}
