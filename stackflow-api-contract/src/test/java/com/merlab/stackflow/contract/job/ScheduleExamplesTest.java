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
package com.merlab.stackflow.contract.job;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.merlab.stackflow.contract.common.ErrorDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Every example of {@link ScheduleExamples} fits its DTO and is valid. */
class ScheduleExamplesTest {

    @ParameterizedTest
    @ValueSource(strings = {ScheduleExamples.CREATE_DAILY, ScheduleExamples.CREATE_EVERY_MINUTE,
            ScheduleExamples.CREATE_SCENARIOS, ScheduleExamples.CREATE_REGRESSION, ScheduleExamples.UPDATE})
    void requests(String json) {
        ScheduleDTO schedule = fromJson(json, ScheduleDTO.class);
        assertValid(schedule);
        assertNull(schedule.id());
    }

    @ParameterizedTest
    @ValueSource(strings = {ScheduleExamples.SCHEDULE, ScheduleExamples.UPDATED, ScheduleExamples.PAUSED})
    void schedules(String json) {
        ScheduleDTO schedule = fromJson(json, ScheduleDTO.class);
        assertValid(schedule);
        assertEquals(schedule.enabled(), schedule.nextFireAt() != null, "a paused schedule has no next time");
    }

    @Test
    void list() {
        for (ScheduleDTO schedule : fromJson(ScheduleExamples.LIST, ScheduleDTO[].class)) {
            assertValid(schedule);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {ScheduleExamples.ERROR_CRON, ScheduleExamples.ERROR_NOT_FOUND})
    void errors(String json) {
        assertValid(fromJson(json, ErrorDTO.class));
    }
}
