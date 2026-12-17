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

import com.merlab.stackflow.domain.error.CapabilityNotSupportedException;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.function.Supplier;

/** What a program loads and stores (GSM3.1). It belongs to one run, so it knows whose data that is. */
public interface StepStorage {

    /** @param ref stored data, such as {@code signal:12} */
    StackElement load(String ref);

    /**
     * @param target {@code signal:<name>} or {@code dataset:<name>}, also without the name; {@code null} if a calculation
     *               stores a signal
     * @return the reference of what was stored
     */
    String save(StackElement element, String target);

    /**
     * The last version of a saved model of the user predicts (N2.2).
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException if the user has no such model
     */
    default StackElement predict(long model, StackElement input) {
        throw new CapabilityNotSupportedException("There are no saved models here");
    }

    /** Everything that is saved during this work is stored together, or nothing at all if it fails. */
    <T> T together(Supplier<T> work);
}
