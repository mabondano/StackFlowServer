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
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.common.ErrorDTO;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests of {@link ModelForgeExamples} and {@link ModelForgeModelDTO}. */
class ModelForgeExamplesTest {

    @Test
    void theExamplesFitTheirClasses() {
        for (String json : List.of(ModelForgeExamples.STATUS_UP, ModelForgeExamples.STATUS_DOWN,
                ModelForgeExamples.STATUS_NOT_INSTALLED)) {
            assertValid(fromJson(json, ModelForgeStatusDTO.class));
        }
        ModelForgeModelDTO[] models = fromJson(ModelForgeExamples.MODELS, ModelForgeModelDTO[].class);
        assertEquals(2, models.length);
        for (ModelForgeModelDTO model : models) {
            assertValid(model);
        }
        for (String json : List.of(ModelForgeExamples.ERROR_NOT_INSTALLED, ModelForgeExamples.ERROR_UNAVAILABLE,
                ModelForgeExamples.ERROR_TIMEOUT)) {
            assertValid(fromJson(json, ErrorDTO.class));
        }
    }
}
