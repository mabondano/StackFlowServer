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
package com.merlab.stackflow.host;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.project.ProjectDTO;
import com.merlab.stackflow.contract.workspace.WorkspaceDTO;
import com.merlab.stackflow.contract.workspace.WorkspaceExamples;
import java.net.http.HttpResponse;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@code /workspaces} (GSM4.3) as a black box against the running server (R5). */
class WorkspacesIT extends AbstractStackflowIT {

    private static final String PROJECTS = ApiPaths.API_BASE + ApiPaths.Projects.RESOURCE;
    private static final String WORKSPACES = ApiPaths.API_BASE + ApiPaths.Workspaces.RESOURCE;

    /** Default Jackson: an unknown field is an error, so extra fields in the response fail the test. */
    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    void aWorkspaceOutlivesItsProject() throws Exception {
        long project = JSON.readValue(sendJson("POST", PROJECTS, "{\"name\":\"it-workspace\"}").body(), ProjectDTO.class)
                .id();
        long id = 0;
        try {
            HttpResponse<String> created = sendJson("POST", WORKSPACES,
                    WorkspaceExamples.CREATE.replace("\"objectId\":4", "\"objectId\":" + project));
            assertEquals(201, created.statusCode(), created.body());
            WorkspaceDTO workspace = JSON.readValue(created.body(), WorkspaceDTO.class);
            id = workspace.id();
            assertTrue(workspace.objectAvailable());
            List<WorkspaceDTO> list = JSON.readValue(get(WORKSPACES).body(), new TypeReference<>() {
            });
            assertTrue(list.contains(workspace));
            HttpResponse<String> changed = sendJson("PUT", WORKSPACES + "/" + id,
                    WorkspaceExamples.UPDATE.replace("\"objectId\":4", "\"objectId\":" + project));
            assertEquals(200, changed.statusCode(), changed.body());
        } finally {
            assertEquals(204, send("DELETE", PROJECTS + "/" + project).statusCode());
        }
        WorkspaceDTO alone = JSON.readValue(get(WORKSPACES + "/" + id).body(), WorkspaceDTO.class);
        assertEquals(false, alone.objectAvailable());
        assertEquals(204, send("DELETE", WORKSPACES + "/" + id).statusCode());
        assertEquals(404, get(WORKSPACES + "/" + id).statusCode());
    }
}
