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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.project.ProjectDTO;
import java.net.http.HttpResponse;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** {@code /projects} (C4.2) as a black box against the running server (R5): create, read, change, delete. */
class ProjectsIT extends AbstractStackflowIT {

    private static final String PROJECTS = ApiPaths.API_BASE + ApiPaths.Projects.RESOURCE;

    /** Default Jackson: an unknown field is an error, so extra fields in the response fail the test. */
    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    void theLifeOfAProject() throws Exception {
        String name = "it-" + UUID.randomUUID().toString().substring(0, 8);
        HttpResponse<String> answer = sendJson("POST", PROJECTS, "{\"name\":\"" + name + "\",\"description\":\"a\"}");
        assertEquals(201, answer.statusCode(), answer.body());
        ProjectDTO created = JSON.readValue(answer.body(), ProjectDTO.class);
        String path = PROJECTS + "/" + created.id();
        try {
            assertEquals(created, JSON.readValue(get(path).body(), ProjectDTO.class));
            assertTrue(Arrays.asList(JSON.readValue(get(PROJECTS).body(), ProjectDTO[].class)).contains(created));

            HttpResponse<String> changed = sendJson("PUT", path, "{\"name\":\"" + name + "\",\"description\":\"b\"}");
            assertEquals(200, changed.statusCode(), changed.body());
            assertEquals(new ProjectDTO(created.id(), name, "b", created.ownerId(), created.createdAt()),
                    JSON.readValue(changed.body(), ProjectDTO.class));
        } finally {
            assertEquals(204, send("DELETE", path).statusCode());
        }
        assertEquals(404, get(path).statusCode());
        assertEquals(401, getAnonymous(PROJECTS).statusCode());
    }
}
