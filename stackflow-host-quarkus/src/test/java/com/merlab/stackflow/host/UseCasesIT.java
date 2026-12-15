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
import com.merlab.stackflow.contract.usecase.MerLabUseCaseDTO;
import com.merlab.stackflow.contract.usecase.UseCaseExamples;
import java.net.http.HttpResponse;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@code /usecases} (GSM8.3, steps GSM10.3) as a black box against the running server (R5). */
class UseCasesIT extends AbstractStackflowIT {

    private static final String PROJECTS = ApiPaths.API_BASE + ApiPaths.Projects.RESOURCE;
    private static final String USE_CASES = ApiPaths.API_BASE + ApiPaths.UseCases.RESOURCE;

    /** Default Jackson: an unknown field is an error, so extra fields in the response fail the test. */
    private static final ObjectMapper JSON = new ObjectMapper();

    private static MerLabUseCaseDTO useCase(int status, HttpResponse<String> answer) throws Exception {
        assertEquals(status, answer.statusCode(), answer.body());
        return JSON.readValue(answer.body(), MerLabUseCaseDTO.class);
    }

    @Test
    void theStepsSayWhetherItIsReady() throws Exception {
        MerLabUseCaseDTO ready = useCase(201, sendJson("POST", USE_CASES, UseCaseExamples.CREATE_STEPS));
        assertEquals(204, send("DELETE", USE_CASES + "/" + ready.id()).statusCode());
        assertEquals("READY", ready.status());
        assertEquals(List.of(), ready.missing());
        String wrong = UseCaseExamples.CREATE_STEPS.replace("\"output\":\"", "\"output\":\"no ");
        assertEquals(400, sendJson("POST", USE_CASES, wrong).statusCode());
    }

    @Test
    void aUseCaseOutlivesItsProject() throws Exception {
        MerLabUseCaseDTO idea = useCase(201, sendJson("POST", USE_CASES, UseCaseExamples.CREATE_IDEA));
        String path = USE_CASES + "/" + idea.id();
        try {
            List<MerLabUseCaseDTO> list = JSON.readValue(get(USE_CASES).body(), new TypeReference<>() {
            });
            assertTrue(list.contains(idea));
            long project = JSON.readValue(sendJson("POST", PROJECTS, "{\"name\":\"it-usecase\"}").body(), ProjectDTO.class)
                    .id();
            try {
                MerLabUseCaseDTO changed = useCase(200, sendJson("PUT", path,
                        "{\"name\":\"Voice\",\"references\":[{\"type\":\"PROJECT\",\"id\":" + project + "}]}"));
                assertEquals(true, changed.references().get(0).available());
            } finally {
                assertEquals(204, send("DELETE", PROJECTS + "/" + project).statusCode());
            }
            assertEquals(false, useCase(200, get(path)).references().get(0).available());
        } finally {
            assertEquals(204, send("DELETE", path).statusCode());
        }
        assertEquals(404, get(path).statusCode());
    }
}
