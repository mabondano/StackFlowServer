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
package com.merlab.stackflow.architecture;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.job.JobStatuses;
import com.merlab.stackflow.contract.job.JobTypes;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.domain.job.JobType;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * DA-005 (D1.1): the enums of the domain and the names of the REST contract are the same, in the same order. The test is
 * here because only this module sees both.
 */
class JobNamesTest {

    private static List<String> names(Enum<?>[] values) {
        return Arrays.stream(values).map(Enum::name).toList();
    }

    @Test
    void jobTypesAreTheSame() {
        assertEquals(JobTypes.ALL, names(JobType.values()));
    }

    @Test
    void jobStatusesAreTheSame() {
        assertEquals(JobStatuses.ALL, names(JobStatus.values()));
        assertEquals(JobStatuses.FINAL, names(Arrays.stream(JobStatus.values()).filter(JobStatus::isFinal)
                .toArray(JobStatus[]::new)));
    }
}
