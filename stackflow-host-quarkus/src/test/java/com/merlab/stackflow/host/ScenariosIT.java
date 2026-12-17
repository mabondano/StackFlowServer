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
import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.pipeline.PipelineExamples;
import com.merlab.stackflow.contract.project.ProjectDTO;
import com.merlab.stackflow.contract.scenario.ScenarioBatchRunDTO;
import com.merlab.stackflow.contract.scenario.ScenarioCompareDTO;
import com.merlab.stackflow.contract.scenario.ScenarioDTO;
import com.merlab.stackflow.contract.scenario.ScenarioExamples;
import com.merlab.stackflow.contract.scenario.ScenarioRunDTO;
import java.net.http.HttpResponse;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@code /scenarios} (GSM5.4) as a black box against the running server (R5). */
class ScenariosIT extends AbstractStackflowIT {

    private static final String PROJECTS = ApiPaths.API_BASE + ApiPaths.Projects.RESOURCE;
    private static final String SCENARIOS = ApiPaths.API_BASE + ApiPaths.Scenarios.RESOURCE;

    /** Default Jackson: an unknown field is an error, so extra fields in the response fail the test. */
    private static final ObjectMapper JSON = new ObjectMapper();

    /** Runs it and waits for the end. */
    private static ScenarioRunDTO run(String path) throws Exception {
        HttpResponse<String> started = sendJson("POST", path + "/runs", ScenarioExamples.RUN_LATEST);
        assertEquals(202, started.statusCode(), started.body());
        for (int i = 0; i < 300; i++) {
            PageDTO<ScenarioRunDTO> page = JSON.readValue(get(path + "/runs").body(), new TypeReference<>() {
            });
            if (page.total() == 1 && page.items().get(0).finishedAt() != null) {
                return page.items().get(0);
            }
            Thread.sleep(100);
        }
        throw new AssertionError("the run does not end");
    }

    /** Other scenarios of the admin may have a reference too. */
    private static void regression(Long scenario) throws Exception {
        HttpResponse<String> started = sendJson("POST", SCENARIOS + "/golden/runs", ScenarioExamples.REGRESSION);
        assertEquals(202, started.statusCode(), started.body());
        ScenarioBatchRunDTO batch = JSON.readValue(started.body(), ScenarioBatchRunDTO.class);
        assertTrue(batch.accepted().contains(scenario), started.body());
        String result = ApiPaths.API_BASE + ApiPaths.Jobs.RESOURCE + "/" + batch.job().jobId() + "/result";
        HttpResponse<String> answer = get(result);
        for (int i = 0; answer.statusCode() == 409 && i < 300; i++) {
            Thread.sleep(100);
            answer = get(result);
        }
        assertEquals("COMPLETED", JSON.readTree(answer.body()).get("status").asText(), answer.body());
    }

    /** A signal joins the scenario and leaves it. */
    private static void data(String path) throws Exception {
        String signals = ApiPaths.API_BASE + ApiPaths.Signals.RESOURCE;
        long signal = JSON.readTree(sendJson("POST", signals, "{\"name\":\"it-scenario\"}").body()).get("id").asLong();
        HttpResponse<String> added = sendJson("POST", path + "/entities",
                ScenarioExamples.ADD_DATA.replace("signal:12", "signal:" + signal));
        assertEquals(201, added.statusCode(), added.body());
        assertEquals(204, send("DELETE", path + "/entities/" + JSON.readTree(added.body()).get("id").asLong()).statusCode());
        assertEquals(204, send("DELETE", signals + "/" + signal).statusCode());
    }

    @Test
    void aDraftGetsItsProjectAndLosesIt() throws Exception {
        HttpResponse<String> created = sendJson("POST", SCENARIOS, ScenarioExamples.CREATE_DRAFT);
        assertEquals(201, created.statusCode(), created.body());
        ScenarioDTO draft = JSON.readValue(created.body(), ScenarioDTO.class);
        assertEquals(List.of("projectId"), draft.missing());
        String path = SCENARIOS + "/" + draft.id();
        try {
            long project = JSON.readValue(sendJson("POST", PROJECTS, "{\"name\":\"it-scenario\"}").body(),
                    ProjectDTO.class).id();
            try {
                assertEquals(200, sendJson("PUT", PROJECTS + "/" + project + "/pipeline", PipelineExamples.SAVE_VOICE)
                        .statusCode());
                HttpResponse<String> changed = sendJson("PUT", path,
                        ScenarioExamples.UPDATE.replace("\"projectId\":4", "\"projectId\":" + project));
                assertEquals(200, changed.statusCode(), changed.body());
                ScenarioDTO ready = JSON.readValue(changed.body(), ScenarioDTO.class);
                assertEquals("READY", ready.status(), changed.body());
                assertEquals(ready, JSON.readValue(get(path).body(), ScenarioDTO.class));
                ScenarioRunDTO run = run(path);
                assertEquals("COMPLETED", run.status());
                HttpResponse<String> golden = sendJson("PUT", path + "/golden",
                        ScenarioExamples.GOLDEN.replace("17", run.id().toString()));
                assertEquals(run.id(), JSON.readValue(golden.body(), ScenarioDTO.class).goldenRunId());
                assertTrue(JSON.readValue(get(path + "/runs/" + run.id() + "/compare/" + run.id()).body(),
                        ScenarioCompareDTO.class).equal());
                regression(draft.id());
                HttpResponse<String> many = sendJson("POST", SCENARIOS + "/runs",
                        ScenarioExamples.RUN_MANY.replace("[5,6,99]", "[" + draft.id() + "]").replace("FIXED", "LATEST"));
                assertEquals(202, many.statusCode(), many.body());
                assertEquals(List.of(draft.id()), JSON.readValue(many.body(), ScenarioBatchRunDTO.class).accepted());
                data(path);
                PageDTO<ScenarioDTO> page = JSON.readValue(get(SCENARIOS + "?limit=1").body(), new TypeReference<>() {
                });
                assertEquals(1, page.items().size());
            } finally {
                assertEquals(204, send("DELETE", PROJECTS + "/" + project).statusCode());
            }
            assertEquals("DRAFT", JSON.readValue(get(path).body(), ScenarioDTO.class).status());
            assertEquals("[]", get(path + "/entities").body());
        } finally {
            assertEquals(204, send("DELETE", path).statusCode());
        }
    }
}
