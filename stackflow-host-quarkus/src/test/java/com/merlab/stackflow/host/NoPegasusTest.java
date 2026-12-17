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

import static com.merlab.stackflow.host.TestAuth.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import com.merlab.stackflow.contract.rag.RagExamples;
import com.merlab.stackflow.ports.PegasusRagPort;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import jakarta.inject.Inject;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Without PegasusRAG everything under {@code /rag} answers 503 and the server stays UP (J1.5). */
@QuarkusTest
class NoPegasusTest {

    private static final String RAG = "/api/v1/rag";

    @Inject
    PegasusRagPort pegasus;

    @Test
    void everythingSaysThatPegasusIsNotInstalled() {
        assumeFalse(pegasus.installed());
        for (String path : List.of("/usecases", "/flows", "/conversations", "/conversations/s1",
                "/conversations/s1/messages", "/run-logs", "/run-logs/a.md", "/run-logs/a.md/analysis",
                "/factory/catalog", "/factory/publications", "/factory/publications/a/script", "/tools")) {
            given().when().get(RAG + path).then().statusCode(503)
                    .body("code", equalTo("ENGINE_NOT_INSTALLED")).body("details[0].message", equalTo("pegasus"));
        }
        given().accept("*/*").when().get(RAG + "/run-logs/a.md/raw").then().statusCode(503);
        given().when().delete(RAG + "/conversations/s1").then().statusCode(503);
        TestUser.with("no-pegasus", List.of("ADMIN", "ANALYST"), token -> {
            post(token, "/rag/scenarios/simple-qa/runs", "{}");
            post(token, "/admin/pegasus/reload", "{}");
            post(token, "/rag/query", RagExamples.QUERY);
            post(token, "/rag/indexing", RagExamples.INDEXING);
            post(token, "/rag/factory/drafts", RagExamples.DRAFT);
            post(token, "/rag/factory/recipes/check", RagExamples.RECIPE);
            post(token, "/rag/factory/publications", RagExamples.PUBLISH);
            post(token, "/rag/factory/publications/a/deactivation", RagExamples.DEACTIVATION);
            post(token, "/rag/factory/publications/a/cleanup", "{}");
            post(token, "/rag/factory/publications/a/script", RagExamples.SCRIPT_CHANGE);
            post(token, "/rag/factory/publications/a/script/rollback", RagExamples.SCRIPT_ROLLBACK);
            post(token, "/rag/tools/generate-midi-file/runs", RagExamples.TOOL_RUN);
            post(token, "/rag/runs/3f2b8c1e-5d47-4a90-8e6b-1c9d7f0a2b34/export", RagExamples.EXPORT);
            post(token, "/jobs", "{\"type\":\"RAG_QUERY\",\"payload\":" + RagExamples.QUERY + "}");
        });
    }

    private static void post(String token, String path, String body) {
        RestAssured.given().header("Authorization", "Bearer " + token).contentType("application/json").body(body)
                .when().post("/api/v1" + path).then().statusCode(503).body("code", equalTo("ENGINE_NOT_INSTALLED"));
    }
}
