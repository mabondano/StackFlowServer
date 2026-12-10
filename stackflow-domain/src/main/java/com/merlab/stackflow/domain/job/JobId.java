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
package com.merlab.stackflow.domain.job;

import java.util.Objects;
import java.util.UUID;

/**
 * Id of a job (D1.1): a random UUID, so nobody can guess the id of somebody else's job. Stored as text of 36 characters
 * ({@code job_queue.id}).
 */
public record JobId(UUID value) {

    public JobId {
        Objects.requireNonNull(value, "value");
    }

    /** A new, random id. */
    public static JobId create() {
        return new JobId(UUID.randomUUID());
    }

    /**
     * Reads the text form, in upper or lower case.
     *
     * @throws IllegalArgumentException if the text is not a complete UUID
     */
    public static JobId parse(String text) {
        UUID uuid = UUID.fromString(text);
        if (!uuid.toString().equalsIgnoreCase(text)) { // fromString also accepts short forms such as 1-1-1-1-1
            throw new IllegalArgumentException("Not a complete UUID: " + text);
        }
        return new JobId(uuid);
    }

    /** The text form, such as {@code 3f2b8c1e-5d47-4a90-8e6b-1c9d7f0a2b34}. */
    @Override
    public String toString() {
        return value.toString();
    }
}
