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

/**
 * How much stored data the server may hold in memory to load it whole (F2.3). Whoever loads a signal, a dataset or
 * a file reserves its bytes first and gives them back when it is done.
 */
public interface MemoryBudget {

    /** Bytes that were reserved; closing gives them back. */
    interface Reservation extends AutoCloseable {
        @Override
        void close();
    }

    /**
     * Reserves the bytes.
     *
     * @param what what is loaded, for the message, such as {@code signal:12}
     * @throws com.merlab.stackflow.domain.error.UnprocessableResultException if they do not fit
     */
    Reservation reserve(long bytes, String what);
}
