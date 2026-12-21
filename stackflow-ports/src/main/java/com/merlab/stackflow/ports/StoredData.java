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

/**
 * Stored data for the stack (F2, DoD of group F): a reference such as {@code signal:12}, {@code dataset:7} or
 * {@code file:3} becomes an element with its values.
 */
public interface StoredData {

    /**
     * The values of one reference of this user; an ADMIN may take the data of everybody.
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException if there is none, or it belongs to another user
     *         and this one is no ADMIN
     * @throws com.merlab.stackflow.domain.error.UnprocessableResultException if it is too large to load whole, or a
     *         file that must be imported first
     */
    StackElement load(String username, String ref);
}
