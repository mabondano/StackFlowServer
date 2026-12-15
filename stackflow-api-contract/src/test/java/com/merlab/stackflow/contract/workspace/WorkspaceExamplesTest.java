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
package com.merlab.stackflow.contract.workspace;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.mapper;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.fasterxml.jackson.databind.JsonNode;
import com.merlab.stackflow.contract.common.ErrorDTO;
import org.junit.jupiter.api.Test;

/** Every example of {@link WorkspaceExamples} fits its DTO and is valid. */
class WorkspaceExamplesTest {

    @Test
    void everyExampleIsValid() throws Exception {
        assertEquals(4, workspace(WorkspaceExamples.CREATE).uiState().size());
        assertNull(workspace(WorkspaceExamples.CREATE_MINIMAL).uiState());
        assertEquals("Results", workspace(WorkspaceExamples.UPDATE).uiState().get("layout"));
        assertEquals(7, workspace(WorkspaceExamples.WORKSPACE).id());
        JsonNode list = mapper().readTree(WorkspaceExamples.LIST);
        assertEquals(2, list.size());
        for (JsonNode one : list) {
            workspace(one.toString());
        }
        for (String json : new String[] {WorkspaceExamples.ERROR_OBJECT, WorkspaceExamples.ERROR_NOT_FOUND}) {
            assertValid(fromJson(json, ErrorDTO.class));
        }
    }

    private static WorkspaceDTO workspace(String json) {
        WorkspaceDTO workspace = fromJson(json, WorkspaceDTO.class);
        assertValid(workspace);
        return workspace;
    }
}
