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
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.rag.RagExamples;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** {@code /rag} of a running server without PegasusRAG (J1.5); with it, this test is skipped. */
class NoPegasusIT extends AbstractExampleIT {

    private static final String RAG = ApiPaths.API_BASE + ApiPaths.Rag.RESOURCE;

    @Test
    void withoutPegasusTheServerIsUpAndTheRagSaysWhy() throws Exception {
        JsonNode info = read(200, get(ApiPaths.API_BASE + "/info"));
        assumeTrue("NOT_INSTALLED".equals(info.at("/engines/pegasus").asText()), info.toString());
        assertEquals("UP", read(200, get(ApiPaths.API_BASE + "/health/ready")).get("status").asText());
        for (String path : List.of("/usecases", "/flows", "/conversations", "/run-logs", "/run-logs/a.md")) {
            assertEquals("ENGINE_NOT_INSTALLED", read(503, get(RAG + path)).get("code").asText(), path);
        }
        assertEquals("ENGINE_NOT_INSTALLED",
                read(503, sendJson("POST", RAG + "/query", RagExamples.QUERY)).get("code").asText());
        assertEquals("ENGINE_NOT_INSTALLED",
                read(503, sendJson("POST", RAG + "/indexing", RagExamples.INDEXING)).get("code").asText());
        assertEquals("ENGINE_NOT_INSTALLED", read(503, sendJson("POST", RAG + "/scenarios/simple-qa/runs", "{}"))
                .get("code").asText());
        assertEquals("ENGINE_NOT_INSTALLED", read(503, sendJson("POST", RAG + "/runs/" + UUID.randomUUID() + "/export",
                RagExamples.EXPORT)).get("code").asText());
        // MerLabCore does not need it
        assertEquals(200, get(ApiPaths.API_BASE + "/ml/algorithms?limit=1").statusCode());
    }
}
