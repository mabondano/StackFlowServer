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
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.core.type.TypeReference;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.common.PageDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Every example of {@link JobExamples} fits its DTO and is valid. */
class JobExamplesTest {

    @ParameterizedTest
    @ValueSource(strings = {JobExamples.CREATE_ECHO, JobExamples.CREATE_SLOW})
    void requests(String json) {
        assertValid(fromJson(json, CreateJobDTO.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {JobExamples.CREATED, JobExamples.RUNNING, JobExamples.CANCELLING})
    void jobs(String json) {
        assertValid(fromJson(json, JobDTO.class));
    }

    @Test
    void pageEventsAndResults() {
        PageDTO<JobDTO> page = fromJson(JobExamples.PAGE, new TypeReference<PageDTO<JobDTO>>() {
        });
        assertValid(page);
        assertEquals(page.total(), page.items().size());
        JobEventsDTO events = fromJson(JobExamples.EVENTS, JobEventsDTO.class);
        assertValid(events);
        assertEquals(events.nextSequence(), events.events().get(2).sequence());
        JobResultDTO result = fromJson(JobExamples.RESULT, JobResultDTO.class);
        assertValid(result);
        assertTrue(result.succeeded());
        assertValid(fromJson(JobExamples.RESULT_FAILED, JobResultDTO.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {JobExamples.FOLLOW_UP, JobExamples.FOLLOW_UP_CANCELLED, JobExamples.FOLLOW_UP_WAITING})
    void followUps(String json) {
        assertValid(fromJson(json, PostProcessTaskDTO.class));
    }

    @Test
    void followUpList() {
        PostProcessTaskDTO[] tasks = fromJson(JobExamples.FOLLOW_UPS, PostProcessTaskDTO[].class);
        assertEquals(2, tasks.length);
        for (PostProcessTaskDTO task : tasks) {
            assertValid(task);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {JobExamples.ERROR_PAYLOAD, JobExamples.ERROR_FILTER, JobExamples.ERROR_NOT_FOUND,
        JobExamples.ERROR_TYPE, JobExamples.ERROR_NOT_FINISHED, JobExamples.ERROR_FINISHED})
    void errors(String json) {
        assertValid(fromJson(json, ErrorDTO.class));
    }
}
