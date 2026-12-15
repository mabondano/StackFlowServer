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
package com.merlab.stackflow.storage.data;

import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.StoredData;

/**
 * Loads stored data onto the stack and saves stack elements (F2.3, DISENO_REVISION_3 §6). References:
 * {@code signal:<id>}, {@code dataset:<id>} and {@code file:<id>}.
 */
public interface DataManagerService extends StoredData {

    /**
     * The stored data as a stack element: a signal as {@code SIGNAL}, a dataset as {@code DATASET}, a text file as
     * {@code TEXT} and a picture as {@code IMAGE} (a data URL).
     *
     * @param username who loads it; only the owner or an ADMIN may
     * @throws com.merlab.stackflow.domain.error.NotFoundException if there is none, or it belongs to another user
     * @throws com.merlab.stackflow.domain.error.UnprocessableResultException if it is too large to load whole, or a
     *         file that must be imported first
     */
    StackElement load(String username, boolean admin, String ref);

    /** For the stack: only the data of the user, also for an ADMIN. */
    @Override
    default StackElement load(String username, String ref) {
        return load(username, false, ref);
    }

    /**
     * Whose data it is, without loading it (GSM2.2).
     *
     * @return the user name, or {@code null} if the owner was deleted
     * @throws com.merlab.stackflow.domain.error.NotFoundException if there is no such data
     */
    String owner(String ref);

    /** As {@link #owner}, but {@code null} if there is no such data, for a caller that goes on without it (GSM5.2). */
    DataOwner findOwner(String ref);

    /**
     * Stores a stack element: {@code SIGNAL} or {@code VECTOR} as a signal, {@code DATASET} as a dataset.
     *
     * @param target {@code signal:<name>} or {@code dataset:<name>}; the name is optional, and without a target
     *               the type decides
     * @return the reference, such as {@code dataset:3}
     */
    String save(String username, StackElement element, String target);
}
