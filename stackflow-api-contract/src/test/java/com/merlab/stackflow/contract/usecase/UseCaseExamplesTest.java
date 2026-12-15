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
package com.merlab.stackflow.contract.usecase;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.mapper;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.job.JobDTO;
import org.junit.jupiter.api.Test;

/** Every example of {@link UseCaseExamples} fits its DTO and is valid. */
class UseCaseExamplesTest {

    @Test
    void everyExampleIsValid() throws Exception {
        assertNull(useCase(UseCaseExamples.CREATE_IDEA).references());
        assertEquals(2, useCase(UseCaseExamples.CREATE).references().size());
        assertEquals(3, useCase(UseCaseExamples.UPDATE).references().size());
        assertEquals(4, useCase(UseCaseExamples.CREATE_STEPS).steps().size());
        assertEquals(4, useCase(UseCaseExamples.CREATE_TRADING).steps().size());
        assertEquals(3, useCase(UseCaseExamples.CREATE_AUDIO).steps().size());
        assertEquals(2, useCase(UseCaseExamples.USE_CASE).id());
        UseCaseRunDTO run = fromJson(UseCaseExamples.RUN, UseCaseRunDTO.class);
        assertValid(run);
        assertTrue(run.finished());
        assertEquals(4, run.steps().size());
        JsonNode runs = mapper().readTree(UseCaseExamples.RUNS).get("items");
        assertEquals(1, runs.size());
        assertValid(fromJson(runs.get(0).toString(), UseCaseRunDTO.class));
        assertValid(fromJson(UseCaseExamples.RUN_JOB, JobDTO.class));
        JsonNode list = mapper().readTree(UseCaseExamples.LIST);
        assertEquals(2, list.size());
        for (JsonNode one : list) {
            useCase(one.toString());
        }
        for (String json : new String[] {UseCaseExamples.ERROR_REFERENCE, UseCaseExamples.ERROR_STEP,
            UseCaseExamples.ERROR_NOT_FOUND, UseCaseExamples.ERROR_NOT_READY, UseCaseExamples.ERROR_NO_RUN}) {
            assertValid(fromJson(json, ErrorDTO.class));
        }
    }

    private static MerLabUseCaseDTO useCase(String json) {
        MerLabUseCaseDTO useCase = fromJson(json, MerLabUseCaseDTO.class);
        assertValid(useCase);
        return useCase;
    }
}
