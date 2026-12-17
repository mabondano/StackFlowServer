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
package com.merlab.stackflow.contract.merlynix;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.mapper;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.common.ErrorDTO;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Every example of {@link MerlynixExamples} fits its DTO and is valid. */
class MerlynixExamplesTest {

    @Test
    void everyExampleIsValid() throws Exception {
        for (String json : List.of(MerlynixExamples.CREATE, MerlynixExamples.CREATE_FUNCTIONS, MerlynixExamples.UPDATE,
                MerlynixExamples.PROGRAM, mapper().readTree(MerlynixExamples.PAGE).get("items").get(0).toString())) {
            assertValid(fromJson(json, MerlynixProgramDTO.class));
        }
        assertEquals(9, fromJson(MerlynixExamples.CREATE, MerlynixProgramDTO.class).code().lines().count());
        for (String json : List.of(MerlynixExamples.RUN, MerlynixExamples.RUN_LOOP, MerlynixExamples.RUN_ALGORITHM,
                MerlynixExamples.RUN_SAVED)) {
            MerlynixRunDTO run = fromJson(json, MerlynixRunDTO.class);
            assertValid(run);
            assertEquals(1, run.inputs().size());
        }
        assertValid(fromJson(MerlynixExamples.RESULT, MerlynixResultDTO.class));
        assertEquals(List.of(400, 403, 404, 409, 422), List.of(error(MerlynixExamples.ERROR_CODE),
                error(MerlynixExamples.ERROR_NOT_YOURS), error(MerlynixExamples.ERROR_NOT_FOUND),
                error(MerlynixExamples.ERROR_NAME), error(MerlynixExamples.ERROR_LINE)));
    }

    @Test
    void wrongFields() {
        assertEquals(Set.of("name", "code"), violatedFields(new MerlynixProgramDTO(null, "two means", null, " ", null,
                null, null, null, null, null, null)));
        assertEquals(Set.of("programId"), violatedFields(new MerlynixRunDTO(0L, null, null, null)));
    }

    private static int error(String json) {
        ErrorDTO error = fromJson(json, ErrorDTO.class);
        assertValid(error);
        return error.status();
    }
}
