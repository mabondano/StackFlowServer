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

import com.merlab.stackflow.domain.merlynix.ProgramFunction;
import com.merlab.stackflow.domain.merlynix.ProgramParam;
import java.util.List;

/** A program that {@link MerlynixPort} has read. */
public interface MerlynixProgram {

    /** Name after {@code pipeline}; {@code null} if the program only has functions. */
    String name();

    /** What it takes from the stack; the last one is the top. */
    List<String> inputs();

    List<ProgramParam> params();

    /** How many values it leaves on the stack. */
    int outputs();

    List<ProgramFunction> functions();
}
