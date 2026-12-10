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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** {@link JobId} (D1.1). */
class JobIdTest {

    @Test
    void theTextFormHas36CharactersAndCanBeReadAgain() {
        JobId id = JobId.create();
        assertEquals(36, id.toString().length());
        assertEquals(id, JobId.parse(id.toString()));
        assertEquals(id, JobId.parse(id.toString().toUpperCase()));
        assertNotEquals(id, JobId.create());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "42", "1-1-1-1-1", "3f2b8c1e-5d47-4a90-8e6b-1c9d7f0a2b34 "})
    void anythingElseIsRefused(String text) {
        assertThrows(IllegalArgumentException.class, () -> JobId.parse(text));
    }
}
