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
package com.merlab.stackflow.contract.model;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;

import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.job.JobDTO;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests of {@link ModelExamples}. */
class ModelExamplesTest {

    @Test
    void theExamplesFitTheirClasses() {
        for (String json : List.of(ModelExamples.CREATE, ModelExamples.CREATE_MODELFORGE, ModelExamples.UPDATE,
                ModelExamples.CREATED, ModelExamples.READY)) {
            assertValid(fromJson(json, ModelDTO.class));
        }
        assertValid(fromJson(ModelExamples.ATTACH, ModelFileDTO.class));
        assertValid(fromJson(ModelExamples.FILE, ModelFileDTO.class));
        assertValid(fromJson(ModelExamples.TRAIN, TrainRequestDTO.class));
        assertValid(fromJson(ModelExamples.PREDICT, PredictRequestDTO.class));
        assertValid(fromJson(ModelExamples.PREDICTION, PredictResultDTO.class));
        assertValid(fromJson(ModelExamples.TRAIN_JOB, JobDTO.class));
        assertValid(fromJson(ModelExamples.PREDICT_JOB, JobDTO.class));
        for (String json : List.of(ModelExamples.ERROR_ALGORITHM, ModelExamples.ERROR_FILE, ModelExamples.ERROR_NOT_FOUND,
                ModelExamples.ERROR_NO_SUCH_FILE, ModelExamples.ERROR_ORIGIN, ModelExamples.ERROR_RECIPE,
                ModelExamples.ERROR_INPUT, ModelExamples.ERROR_TRAINING, ModelExamples.ERROR_NOT_TRAINED,
                ModelExamples.ERROR_MODELFORGE)) {
            assertValid(fromJson(json, ErrorDTO.class));
        }
    }
}
