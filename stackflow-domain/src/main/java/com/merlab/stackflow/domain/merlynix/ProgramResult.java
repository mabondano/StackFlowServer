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
package com.merlab.stackflow.domain.merlynix;

import com.merlab.stackflow.domain.stack.StackElement;
import java.util.List;

/**
 * What a program gives.
 *
 * @param output the values of its line {@code output}; the last one goes on top of the stack
 */
public record ProgramResult(List<StackElement> output, List<ProgramAlert> alerts) {

    public ProgramResult {
        output = List.copyOf(output);
        alerts = List.copyOf(alerts);
    }
}
