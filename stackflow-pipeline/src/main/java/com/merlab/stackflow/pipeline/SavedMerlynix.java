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
package com.merlab.stackflow.pipeline;

import com.merlab.stackflow.domain.merlynix.ProgramFunction;
import com.merlab.stackflow.domain.merlynix.ProgramParam;
import java.time.Instant;
import java.util.List;

/**
 * A saved Merlynix program (N2.3).
 *
 * @param inputs    what it takes from the stack, the last one from the top
 * @param outputs   how many values it leaves there
 * @param createdBy {@code null} after the user was deleted
 */
public record SavedMerlynix(long id, String name, String description, String code, List<String> inputs,
        List<ProgramParam> params, int outputs, List<ProgramFunction> functions, Long createdBy, Instant createdAt,
        Instant updatedAt) {

    public SavedMerlynix {
        inputs = List.copyOf(inputs);
        params = List.copyOf(params);
        functions = List.copyOf(functions);
    }
}
