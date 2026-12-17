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
package com.merlab.stackflow.plugin;

import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * An operation of a plugin. Several threads may use it at the same time.
 *
 * @param token       what is written to use it, without spaces and quotes; no other operation has it. Better with a
 *                    prefix, such as {@code ex.above}
 * @param name        readable name
 * @param category    group for {@code GET /operations}, such as {@code Statistics}
 * @param arity       how many elements it takes from the stack
 * @param description what it does
 * @param example     how to write it, such as {@code sig1 2 ex.above}
 * @param calculation gets exactly {@code arity} elements, bottom first, with their values and never a reference; returns
 *                    what goes on the stack, bottom first. An {@link IllegalArgumentException} says that it cannot work
 *                    with these values: its message goes to the user
 */
public record PluginOperation(String token, String name, String category, int arity, String description, String example,
        Function<List<StackElement>, List<StackElement>> calculation) {

    public PluginOperation {
        Objects.requireNonNull(calculation, "calculation");
        describe(token, name, category, arity, description, example); // the same rules as for every operation
    }

    /** As it appears in {@code GET /operations}. */
    public OperationDescriptor descriptor() {
        return describe(token, name, category, arity, description, example);
    }

    private static OperationDescriptor describe(String token, String name, String category, int arity, String description,
            String example) {
        return new OperationDescriptor(token, name, category, arity, description, example, OperationSource.PLUGIN, false);
    }
}
