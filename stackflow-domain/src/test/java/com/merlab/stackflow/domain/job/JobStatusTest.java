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
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** {@link JobStatus} (D1.1): the whole table of DISENO_CLASES_REST §4.1, all 36 pairs. */
class JobStatusTest {

    @ParameterizedTest(name = "from {0}")
    @CsvSource({
        // from,    PENDING, RUNNING, CANCELLING, COMPLETED, FAILED, CANCELLED
        "PENDING,    false,   true,    false,      false,     false,  true",
        "RUNNING,    false,   false,   true,       true,      true,   false",
        "CANCELLING, false,   false,   false,      true,      true,   true",
        "COMPLETED,  false,   false,   false,      false,     false,  false",
        "FAILED,     false,   false,   false,      false,     false,  false",
        "CANCELLED,  false,   false,   false,      false,     false,  false"})
    void theTableOfTheDesign(JobStatus from, boolean pending, boolean running, boolean cancelling, boolean completed,
            boolean failed, boolean cancelled) {
        assertEquals(pending, from.canTransitionTo(JobStatus.PENDING));
        assertEquals(running, from.canTransitionTo(JobStatus.RUNNING));
        assertEquals(cancelling, from.canTransitionTo(JobStatus.CANCELLING));
        assertEquals(completed, from.canTransitionTo(JobStatus.COMPLETED));
        assertEquals(failed, from.canTransitionTo(JobStatus.FAILED));
        assertEquals(cancelled, from.canTransitionTo(JobStatus.CANCELLED));
        assertFalse(from.canTransitionTo(null));
    }
}
