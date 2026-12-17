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
package com.merlab.stackflow.contract.pipeline;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.mapper;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.fasterxml.jackson.databind.JsonNode;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.job.JobDTO;
import com.merlab.stackflow.contract.job.JobTypes;
import org.junit.jupiter.api.Test;

/** Every example of {@link PipelineExamples} fits its DTO and is valid. */
class PipelineExamplesTest {

    @Test
    void everyExampleIsValid() throws Exception {
        assertEquals(3, pipeline(PipelineExamples.SAVE_VOICE).steps().size());
        assertEquals(2, pipeline(PipelineExamples.SAVE_PRICES).steps().size());
        assertEquals("ALGORITHM", pipeline(PipelineExamples.SAVE_CLUSTERS).steps().get(0).kind());
        String code = (String) pipeline(PipelineExamples.SAVE_MERLYNIX).steps().get(0).params().get("code");
        assertEquals(9, code.lines().count());
        assertEquals(0, pipeline(PipelineExamples.SAVE_EMPTY).steps().size());
        assertEquals(3, pipeline(PipelineExamples.PIPELINE).version());
        assertNull(pipeline(PipelineExamples.EMPTY).version());
        JsonNode items = mapper().readTree(PipelineExamples.VERSIONS).get("items");
        assertEquals(2, items.size());
        for (JsonNode item : items) {
            pipeline(item.toString());
        }
        for (String json : new String[] {PipelineExamples.USE_VERSION, PipelineExamples.CURRENT_VERSION}) {
            CurrentVersionDTO version = fromJson(json, CurrentVersionDTO.class);
            assertValid(version);
            assertEquals(1, version.version());
        }
        for (String json : new String[] {PipelineExamples.RUN_VOICE, PipelineExamples.RUN_PRICES, PipelineExamples.RUN_PARTS,
            PipelineExamples.RUN_CLUSTERS, PipelineExamples.RUN_STORED}) {
            PipelineRunRequestDTO run = fromJson(json, PipelineRunRequestDTO.class);
            assertValid(run);
            assertEquals(1, run.config().size());
        }
        assertEquals(2, fromJson(PipelineExamples.RUN_MERLYNIX, PipelineRunRequestDTO.class).config().size());
        JobDTO job = fromJson(PipelineExamples.RUN_JOB, JobDTO.class);
        assertValid(job);
        assertEquals(JobTypes.ML_PIPELINE, job.type());
        assertEquals(409, error(PipelineExamples.ERROR_MISSING));
        assertEquals(400, error(PipelineExamples.ERROR_STEPS));
        assertEquals(400, error(PipelineExamples.ERROR_BATCH));
        assertEquals(400, error(PipelineExamples.ERROR_VERSION));
        assertEquals(403, error(PipelineExamples.ERROR_NOT_OWNER));
    }

    private static PipelineDTO pipeline(String json) {
        PipelineDTO pipeline = fromJson(json, PipelineDTO.class);
        assertValid(pipeline);
        return pipeline;
    }

    private static int error(String json) {
        ErrorDTO error = fromJson(json, ErrorDTO.class);
        assertValid(error);
        return error.status();
    }
}
