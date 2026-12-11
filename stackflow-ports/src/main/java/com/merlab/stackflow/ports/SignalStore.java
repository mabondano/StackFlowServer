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

import com.merlab.stackflow.domain.stack.StackElement;
import java.util.function.Supplier;

/** Where the RPN operation {@code save} puts a signal (E5.15): the database of StackFlow. */
public interface SignalStore {

    /**
     * Stores a signal. Its name is the {@code name} or {@code title} of its {@code meta}, or else "signal".
     *
     * @param username its owner
     * @return the reference to it, such as {@code signal:12}
     * @throws com.merlab.stackflow.domain.error.NotFoundException if there is no such user
     */
    String save(String username, StackElement signal);

    /** Everything that is saved during this work is stored together, or nothing at all if it fails. */
    <T> T together(Supplier<T> work);
}
