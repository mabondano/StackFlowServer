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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.merlab.stackflow.contract.common.ApiPaths;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/**
 * Everything the miniserver of PegasusRAG can do, the REST can do (J6.1, DISENO_REST_UNIFICADO §5.6): one test for each
 * of its endpoints, named like it. Its pages belong to FlowScope, and {@code /user-factory} comes with J7 and J8. Like
 * {@link PegasusIT}, it needs the Mac mini.
 */
@EnabledIfSystemProperty(named = "stackflow.it.pegasus", matches = "true")
class PegasusParityIT extends AbstractExampleIT {

    private static final String RAG = ApiPaths.API_BASE + ApiPaths.Rag.RESOURCE;
    private static final String JOBS = ApiPaths.API_BASE + ApiPaths.Jobs.RESOURCE;
    private static final int LONGEST_SECONDS = 300;
    private static final String QUESTION =
            "{\"useCaseId\":\"simple-qa\",\"sessionId\":\"it\",\"userInput\":\"What is RAG?\"}";

    private static JsonNode end(String job) throws Exception {
        for (int second = 0; second < LONGEST_SECONDS; second++) {
            HttpResponse<String> answer = get(JOBS + "/" + job + "/result");
            if (answer.statusCode() != 409) {
                JsonNode end = read(200, answer);
                assertTrue(end.hasNonNull("result"), end.toString());
                return end.get("result");
            }
            Thread.sleep(1000);
        }
        throw new AssertionError("job " + job + " does not end");
    }

    @Test
    void health() throws Exception {
        JsonNode health = read(200, get(ApiPaths.API_BASE + "/health/ready"));
        assertEquals("UP", health.get("status").asText());
        for (JsonNode part : health.get("components")) {
            if ("pegasus".equals(part.get("name").asText())) {
                assertEquals("UP", part.get("status").asText());
                return;
            }
        }
        throw new AssertionError(health.toString());
    }

    @Test
    void flows() throws Exception {
        assertFalse(read(200, get(RAG + "/flows")).get("flows").isEmpty());
    }

    @Test
    void useCases() throws Exception {
        JsonNode useCases = read(200, get(RAG + "/usecases")).get("useCases");
        assertTrue(useCases.findValuesAsText("id").contains("simple-qa"), useCases.toString());
    }

    @Test
    void query() throws Exception {
        assertTrue(read(200, sendJson("POST", RAG + "/query", QUESTION)).get("valid").asBoolean());
    }

    /** A technical check of the engine, and one that runs a use case. */
    @Test
    void scenario() throws Exception {
        for (String name : new String[] {"flowgraph-smoke", "simple-qa"}) {
            JsonNode result = end(read(202, sendJson("POST", RAG + "/scenarios/" + name + "/runs", "{}")).get("jobId")
                    .asText());
            assertFalse(result.isEmpty(), name);
        }
    }

    /** What its console runs is a use case with a command; here it is a job like any other. */
    @Test
    void command() throws Exception {
        String command = "{\"useCaseId\":\"midi-progression\",\"sessionId\":\"it\",\"userInput\":\"C Am F G\"}";
        JsonNode answer = end(read(202, sendJson("POST", JOBS, "{\"type\":\"RAG_QUERY\",\"payload\":" + command + "}"))
                .get("jobId").asText());
        assertEquals("midi-progression", answer.get("useCaseId").asText());
        assertFalse(answer.get("finalOutput").asText().isBlank(), answer.toString());
    }

    @Test
    void runsLatest() throws Exception {
        String location = sendJson("POST", RAG + "/query", QUESTION).headers().firstValue("Location").orElseThrow();
        JsonNode latest = read(200, get(JOBS + "?type=RAG_QUERY&limit=1")).at("/items/0");
        assertTrue(location.endsWith("/" + latest.get("jobId").asText()), latest.toString());
        assertEquals("COMPLETED", latest.get("status").asText());
    }

    /** {@code /run-logs}, {@code /run-logs/raw} and {@code /run-logs/analyze}. */
    @Test
    void runLogs() throws Exception {
        read(200, sendJson("POST", RAG + "/query", QUESTION));
        String log = RAG + "/run-logs/" + read(200, get(RAG + "/run-logs?limit=1")).at("/items/0/id").asText();
        assertEquals(200, get(log).statusCode());
        assertFalse(get(log + "/raw").body().isBlank());
        assertFalse(read(200, get(log + "/analysis")).isEmpty());
    }
}
