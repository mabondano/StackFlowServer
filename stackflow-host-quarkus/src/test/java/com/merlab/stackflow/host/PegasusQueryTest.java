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

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.merlab.stackflow.contract.project.ProjectExamples;
import com.merlab.stackflow.contract.rag.RagExamples;
import com.merlab.stackflow.ports.PegasusRagPort;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.restassured.RestAssured;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * {@code POST /rag/query} with the real PegasusRAG and an Ollama made here, so that it can also fail: 200, 422, 503 and
 * 504 (J3.4). The real Mac mini is asked in {@link PegasusIT}.
 */
@QuarkusTest
@TestProfile(PegasusQueryTest.LocalOllama.class)
class PegasusQueryTest {

    /** The port of Ollama is fixed; this address leaves an Ollama of this computer alone. */
    private static final String HOST = "127.0.0.2";
    private static final int PORT = 11434;

    /** PegasusRAG looks for its models at the Ollama of this test. */
    public static class LocalOllama implements QuarkusTestProfile {

        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("stackflow.pegasus.host", HOST, "stackflow.pegasus.dir", "target/pegasus-test");
        }
    }

    @Inject
    PegasusRagPort pegasus;

    @Test
    void everyEndOfAQuestionHasItsStatus() {
        assumeTrue(pegasus.installed());
        TestUser.with("pegasus-query", List.of("ANALYST"), token -> {
            withOllama(200, "{\"model\":\"m\",\"response\":\"Made by the test\"}", () -> {
                ask(token, RagExamples.QUERY_LIVE).statusCode(200).body("valid", equalTo(true))
                        .body("finalOutput", equalTo("Made by the test"))
                        .body("trace.events.operator", hasItem("llm-generation"));
                ask(token, RagExamples.QUERY_LIVE.replace("{\"use", "{\"orchestrationMode\":\"FULL_RAG\",\"use"))
                        .statusCode(409).body("code", equalTo("CAPABILITY_NOT_SUPPORTED"));
            });
            withOllama(500, "{\"error\":\"model is broken\"}", () -> ask(token, RagExamples.QUERY_LIVE)
                    .statusCode(422).body("valid", equalTo(false)).body("errors.size()", not(equalTo(0))));
            withOllama(0, "", () -> ask(token, RagExamples.QUERY_LIVE)
                    .statusCode(504).body("code", startsWith("UPSTREAM")));
            ask(token, RagExamples.QUERY_LIVE).statusCode(503).body("code", equalTo("ENGINE_UNAVAILABLE"));
        });
    }

    /** The only way from PegasusRAG to MerLabCore: an answer is saved, and a pipeline loads it (J5.3). */
    @Test
    void anAnswerGoesIntoAPipeline() {
        assumeTrue(pegasus.installed());
        TestUser.with("pegasus-export", List.of("ANALYST"), token -> withOllama(200,
                "{\"model\":\"m\",\"response\":\"[{\\\"rpm\\\":1500,\\\"bar\\\":6},{\\\"rpm\\\":2900,\\\"bar\\\":9}]\"}",
                () -> {
                    String job = ask(token, RagExamples.QUERY_LIVE).statusCode(200).extract().header("Location")
                            .replaceAll(".*/", "");
                    String export = "/api/v1/rag/runs/" + job + "/export";
                    String ref = as(token).body("{\"format\":\"JSON\",\"target\":\"DATASET\",\"name\":\"pumps\"}")
                            .when().post(export).then().statusCode(201).body("name", equalTo("pumps"))
                            .body("ref", startsWith("dataset:")).extract().path("ref");
                    String dataset = "/api/v1/datasets/" + ref.substring("dataset:".length());
                    as(token).when().get(dataset).then().statusCode(200).body("columns", hasItem("bar"))
                            .body("rows", equalTo(2)).body("origin", equalTo("JOB"));
                    as(token).body(RagExamples.EXPORT).when().post(export).then().statusCode(422);
                    String file = as(token).body(RagExamples.EXPORT_FILE).when().post(export).then().statusCode(201)
                            .extract().path("ref");

                    int project = as(token).body(ProjectExamples.CREATE).when().post("/api/v1/projects").then()
                            .statusCode(201).extract().path("id");
                    String pipeline = "/api/v1/projects/" + project + "/pipeline";
                    as(token).body("{\"steps\":[{\"kind\":\"LOAD\",\"operation\":\"" + file + "\"},"
                            + "{\"kind\":\"LOAD\",\"operation\":\"" + ref + "\"}]}").when().put(pipeline).then()
                            .statusCode(200);
                    String run = as(token).body("{}").when().post(pipeline + "/runs").then().statusCode(202)
                            .extract().path("jobId");
                    assertEquals(List.of("TEXT", "DATASET"), outputs(token, run));
                    as(token).when().delete("/api/v1/projects/" + project).then().statusCode(204);
                    as(token).when().delete(dataset).then().statusCode(204);
                    as(token).when().delete("/api/v1/files/" + file.substring("file:".length())).then().statusCode(204);
                    as(token).body(RagExamples.EXPORT).when().post(export.replace(job, run)).then().statusCode(409);
                }));
    }

    private static List<String> outputs(String token, String job) {
        for (int attempt = 0; attempt < 100; attempt++) {
            var answer = as(token).when().get("/api/v1/jobs/" + job + "/result");
            if (answer.statusCode() == 200) {
                return answer.then().extract().path("result.outputs.type");
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        throw new AssertionError("the pipeline does not end");
    }

    private static RequestSpecification as(String token) {
        return RestAssured.given().header("Authorization", "Bearer " + token).contentType("application/json");
    }

    private static ValidatableResponse ask(String token, String question) {
        return as(token).body(question).when().post("/api/v1/rag/query").then();
    }

    /** @param status of every answer of the model; 0 cuts the connection, for PegasusRAG the same as too slow */
    private static void withOllama(int status, String answer, Runnable test) {
        HttpServer ollama;
        try {
            ollama = HttpServer.create(new InetSocketAddress(HOST, PORT), 0);
        } catch (IOException e) {
            throw new IllegalStateException(HOST + ":" + PORT + " is not free", e);
        }
        ollama.createContext("/", exchange -> answer(exchange, status, answer));
        ollama.createContext("/api/version", exchange -> answer(exchange, 200, "{\"version\":\"test\"}"));
        ollama.start();
        try {
            test.run();
        } finally {
            ollama.stop(0);
        }
    }

    private static void answer(HttpExchange exchange, int status, String answer) throws IOException {
        try (exchange) {
            exchange.getRequestBody().readAllBytes();
            if (status != 0) {
                byte[] body = answer.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(status, body.length);
                exchange.getResponseBody().write(body);
            }
        }
    }
}
