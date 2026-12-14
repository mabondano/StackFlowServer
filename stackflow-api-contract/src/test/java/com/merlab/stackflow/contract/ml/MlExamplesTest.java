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
package com.merlab.stackflow.contract.ml;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.job.JobDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Every example of {@link MlExamples} fits its DTO and is valid. */
class MlExamplesTest {

    @Test
    void answers() {
        assertValid(fromJson(MlExamples.K_MEANS, AlgorithmDTO.class));
        assertValid(fromJson(MlExamples.RUN, AlgorithmResultDTO.class));
        AlgorithmExamples.ALL.forEach(example -> assertValid(fromJson(example.body(), AlgorithmRunDTO.class)));
        assertValid(fromJson(MlExamples.RESULT_K_MEANS, AlgorithmResultDTO.class));
        assertEquals("ML_ALGORITHM", assertJob(fromJson(MlExamples.ALGORITHM_JOB, JobDTO.class)).type());
        assertEquals("ML_EXAMPLE", assertJob(fromJson(MlExamples.RUN_JOB, JobDTO.class)).type());
    }

    private static JobDTO assertJob(JobDTO job) {
        assertValid(job);
        return job;
    }

    @ParameterizedTest
    @ValueSource(strings = {MlExamples.ERROR_ALGORITHM, MlExamples.ERROR_EXAMPLE, MlExamples.ERROR_WINDOW,
        MlExamples.ERROR_FAILED, MlExamples.ERROR_INPUT, MlExamples.ERROR_COMPONENT, MlExamples.ERROR_VALUES})
    void errors(String json) {
        assertValid(fromJson(json, ErrorDTO.class));
    }
}
