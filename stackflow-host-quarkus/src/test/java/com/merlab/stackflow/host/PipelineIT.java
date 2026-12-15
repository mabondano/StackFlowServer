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
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.job.JobDTO;
import com.merlab.stackflow.contract.job.JobEventsDTO;
import com.merlab.stackflow.contract.pipeline.CurrentVersionDTO;
import com.merlab.stackflow.contract.pipeline.PipelineDTO;
import com.merlab.stackflow.contract.pipeline.PipelineExamples;
import com.merlab.stackflow.contract.pipeline.PipelineRunResultDTO;
import com.merlab.stackflow.contract.project.ProjectDTO;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@code /projects/{id}/pipeline} (GSM2.4) as a black box against the running server (R5). */
class PipelineIT extends AbstractStackflowIT {

    private static final String PROJECTS = ApiPaths.API_BASE + ApiPaths.Projects.RESOURCE;

    /** Default Jackson: an unknown field is an error, so extra fields in the response fail the test. */
    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    void aPipelineIsSavedChangedAndTakenBack() throws Exception {
        long project = JSON.readValue(sendJson("POST", PROJECTS, "{\"name\":\"it-pipeline\"}").body(), ProjectDTO.class)
                .id();
        String pipeline = PROJECTS + "/" + project + "/pipeline";
        try {
            HttpResponse<String> saved = sendJson("PUT", pipeline, PipelineExamples.SAVE_VOICE);
            assertEquals(200, saved.statusCode(), saved.body());
            PipelineDTO first = JSON.readValue(saved.body(), PipelineDTO.class);
            assertEquals(first, JSON.readValue(get(pipeline).body(), PipelineDTO.class));
            assertEquals(200, sendJson("PUT", pipeline, PipelineExamples.SAVE_CLUSTERS).statusCode());
            assertEquals(new CurrentVersionDTO(project, 1), JSON.readValue(
                    sendJson("PUT", pipeline + "/current-version", PipelineExamples.USE_VERSION).body(),
                    CurrentVersionDTO.class));
            PageDTO<PipelineDTO> versions = JSON.readValue(get(pipeline + "/versions").body(), new TypeReference<>() {
            });
            assertEquals(2, versions.total());
            assertTrue(versions.items().contains(first));
        } finally {
            assertEquals(204, send("DELETE", PROJECTS + "/" + project).statusCode());
        }
        assertEquals(404, get(pipeline).statusCode());
    }

    /** With the real MerLabCore; the steps come by WebSocket while it runs (DoD of GSM3). */
    @Test
    void aPipelineRuns() throws Exception {
        long project = JSON.readValue(sendJson("POST", PROJECTS, "{\"name\":\"it-pipeline\"}").body(), ProjectDTO.class)
                .id();
        String pipeline = PROJECTS + "/" + project + "/pipeline";
        try {
            assertEquals(200, sendJson("PUT", pipeline, PipelineExamples.SAVE_VOICE).statusCode());
            HttpResponse<String> started = sendJson("POST", pipeline + "/runs", PipelineExamples.RUN_VOICE);
            assertEquals(202, started.statusCode(), started.body());
            String job = JSON.readValue(started.body(), JobDTO.class).jobId();
            JobSocketClient client = JobSocketClient.connect(HttpClient.newHttpClient(), baseUrl + "/ws/jobs/" + job,
                    "Authorization", "Bearer " + token());
            List<String> steps = new ArrayList<>();
            JobEventsDTO news;
            do {
                news = client.next();
                news.events().stream().filter(event -> event.node() != null)
                        .forEach(event -> steps.add(event.node() + " " + event.status()));
            } while (!news.finished());
            assertEquals("COMPLETED", news.status());
            assertEquals(List.of("steps[0] STARTED", "steps[0] COMPLETED", "steps[1] STARTED", "steps[1] COMPLETED",
                    "steps[2] STARTED", "steps[2] COMPLETED"), steps);
            JsonNode result = JSON.readTree(get(ApiPaths.API_BASE + "/jobs/" + job + "/result").body()).get("result");
            PipelineRunResultDTO run = JSON.treeToValue(result, PipelineRunResultDTO.class);
            assertEquals(1, run.pipelineVersion());
            assertEquals("COMPLEX_VECTOR", run.outputs().get(0).type());
            assertEquals(Map.of("cutoff", 0.2), run.config());
        } finally {
            assertEquals(204, send("DELETE", PROJECTS + "/" + project).statusCode());
        }
    }
}
