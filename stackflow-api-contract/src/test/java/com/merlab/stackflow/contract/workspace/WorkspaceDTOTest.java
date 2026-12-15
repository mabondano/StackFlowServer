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
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link WorkspaceDTO} (DISENO_GSM §3). */
class WorkspaceDTOTest {

    @Test
    void readsTheDocumentedJson() {
        WorkspaceDTO workspace = new WorkspaceDTO(7L, "Audio development", "PROJECT", 4L,
                Map.of("layout", "Full editor"), true, "2026-12-15T12:00:00Z", "2026-12-15T12:30:00Z");
        String json = "{\"id\":7,\"name\":\"Audio development\",\"objectType\":\"PROJECT\",\"objectId\":4,"
                + "\"uiState\":{\"layout\":\"Full editor\"},\"objectAvailable\":true,"
                + "\"createdAt\":\"2026-12-15T12:00:00Z\",\"updatedAt\":\"2026-12-15T12:30:00Z\"}";
        assertEquals(workspace, fromJson(json, WorkspaceDTO.class));
        assertEquals(json, toJson(workspace));
        assertValid(workspace);
    }

    @Test
    void fieldsAreChecked() {
        for (String type : WorkspaceDTO.OBJECT_TYPE_PATTERN.split("[|]")) {
            assertValid(WorkspaceDTO.request("w", type, 1L, null));
        }
        assertEquals(Set.of("name", "objectType", "objectId"),
                violatedFields(WorkspaceDTO.request(" ", "AGENT", null, null)));
        assertEquals(Set.of("objectType"), violatedFields(WorkspaceDTO.request("w", "MCP_SERVER", 1L, null)));
    }
}
