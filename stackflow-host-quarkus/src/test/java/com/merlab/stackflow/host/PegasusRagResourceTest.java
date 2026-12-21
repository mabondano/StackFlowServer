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
import static com.merlab.stackflow.host.TestAuth.givenAs;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.application.rag.UnavailablePegasusRag;
import com.merlab.stackflow.application.rag.UnavailableUseCaseFactory;
import com.merlab.stackflow.contract.rag.RagExamples;
import com.merlab.stackflow.contract.rag.RagResponseDTO;
import com.merlab.stackflow.domain.error.CapabilityNotSupportedException;
import com.merlab.stackflow.domain.error.EngineUnavailableException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.rag.Conversation;
import com.merlab.stackflow.domain.rag.FactoryPublished;
import com.merlab.stackflow.domain.rag.RagAudit;
import com.merlab.stackflow.domain.rag.RagDocument;
import com.merlab.stackflow.domain.rag.RagOutcome;
import com.merlab.stackflow.domain.rag.RagQuery;
import com.merlab.stackflow.domain.rag.RagResult;
import com.merlab.stackflow.domain.rag.RagSource;
import com.merlab.stackflow.domain.rag.RagTool;
import com.merlab.stackflow.domain.rag.RagTrace;
import com.merlab.stackflow.domain.rag.RagUseCase;
import com.merlab.stackflow.domain.rag.RunLog;
import com.merlab.stackflow.ports.PegasusRagPort;
import com.merlab.stackflow.ports.UseCaseFactoryPort;
import io.quarkus.test.junit.QuarkusMock;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.specification.RequestSpecification;
import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code /rag} (J1.3) with a simulated PegasusRAG; without one see {@link NoPegasusTest}. */
@QuarkusTest
class PegasusRagResourceTest {

    private static final String RAG = "/api/v1/rag";

    /** Answers "Valid …", refuses "Invalid …" and breaks down at anything else. */
    private static final class Simulated extends UnavailablePegasusRag {

        @Override
        public boolean installed() {
            return true;
        }

        @Override
        public List<RagUseCase> useCases() {
            return List.of(new RagUseCase("doc-summary", "Document summary", null, "DOCUMENT", null, List.of("short"),
                    "What is it about?"));
        }

        @Override
        public List<String> flows() {
            return List.of("simple-qa");
        }

        @Override
        public RagResult query(RagQuery query, JobContext context) {
            if (!query.input().contains("alid")) {
                throw new EngineUnavailableException(ENGINE, "PegasusRAG cannot reach Ollama");
            }
            return new RagResult(RagOutcome.COMPLETED, query.input().startsWith("Valid"), query.useCaseId(), "An answer",
                    "TEXT", List.of(new RagSource(RagSource.SOURCE, "S1", 0.5, "a passage")), null,
                    new RagTrace("t1", "doc-summary", query.mode(), List.of(new RagTrace.Event("llm", "OK", 5))),
                    new RagAudit("PASSED", null, null));
        }

        @Override
        public List<RagTool> tools() {
            return List.of(new RagTool("generate-midi-file", List.of("fileName", "content")));
        }

        @Override
        public RagTool.Result runTool(String id, Map<String, String> parameters, byte[] content) {
            byte[] bytes = content == null ? new byte[] {1, 2, 3} : content;
            return new RagTool.Result("Done", parameters,
                    new RagDocument("song.mid", bytes.length, () -> new ByteArrayInputStream(bytes)));
        }

        @Override
        public RagResult runScenario(String name, JobContext context) {
            return new RagResult(RagOutcome.ABORTED, false, name, null, null, null, null, null, null);
        }

        @Override
        public List<Conversation> conversations() {
            throw new CapabilityNotSupportedException("PegasusRAG keeps no conversations");
        }

        @Override
        public Conversation conversation(String sessionId) {
            return Conversation.none(sessionId, Conversation.State.MEMORY_NOT_CONFIGURED);
        }

        @Override
        public Conversation.Messages messages(String sessionId, int limit) {
            return new Conversation.Messages(2, List.of(new Conversation.Message(1, "assistant", "Hello", null)));
        }

        @Override
        public List<RunLog> runLogs(int limit) {
            return List.of(runLog("a.md"));
        }

        @Override
        public RunLog runLog(String id) {
            if (!"a.md".equals(id)) {
                throw new NotFoundException("Run log not found: " + id);
            }
            return new RunLog(id, null, "doc-summary", "OK", null, 5, List.of(new RunLog.Entry(1, null, "INFO", null, "Hi")));
        }

        @Override
        public String runLogText(String id) {
            return "# " + runLog(id).useCaseId();
        }

        @Override
        public RunLog.Analysis analyzeRunLog(String id) {
            return new RunLog.Analysis(id, null, null, "doc-summary", null, null, "OK", true, 5, "llama3.2:3b", null, null,
                    null);
        }
    }

    @BeforeEach
    void withPegasus() {
        QuarkusMock.installMockForType(new Simulated(), PegasusRagPort.class);
    }

    private static String question(String text) {
        return "{\"useCaseId\":\"doc-summary\",\"sessionId\":\"s1\",\"userInput\":\"" + text + "\"}";
    }

    private static RequestSpecification as(String token) {
        return RestAssured.given().header("Authorization", "Bearer " + token);
    }

    /** Every field of the answer is one of the DTO. */
    private static RagResponseDTO read(String json) {
        try {
            return new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, true)
                    .readValue(json, RagResponseDTO.class);
        } catch (JsonProcessingException e) {
            throw new AssertionError(json, e);
        }
    }

    @Test
    void answersAQuestionAndKeepsItAsAJob() {
        TestUser.with("rag-answers", List.of("ADMIN", "ANALYST"), token -> {
            var answer = as(token).contentType("application/json").body(question("Valid question")).when().post(RAG + "/query")
                    .then().statusCode(200).header("Location", containsString("/stackflow/api/v1/jobs/")).extract();
            RagResponseDTO read = read(answer.asString());
            assertEquals("An answer", read.finalOutput());
            assertEquals("S1", read.artifacts().get(0).id());
            assertEquals("t1", read.trace().traceId());
            assertEquals("PASSED", read.auditResponse().validation());
            String job = answer.header("Location").replaceAll(".*/", "");
            as(token).when().get("/api/v1/jobs/" + job + "/result").then().statusCode(200)
                    .body("type", equalTo("RAG_QUERY")).body("result.finalOutput", equalTo("An answer"));
        });
    }

    @Test
    void everyEndOfAQuestionHasItsStatus() {
        TestUser.with("rag-ends", List.of("ADMIN", "ANALYST"), token -> {
            as(token).contentType("application/json").body(question("Invalid question")).when().post(RAG + "/query")
                    .then().statusCode(422).body("valid", equalTo(false)).body("finalOutput", equalTo("An answer"));
            as(token).contentType("application/json").body(question("Off")).when().post(RAG + "/query")
                    .then().statusCode(503).body("code", equalTo("ENGINE_UNAVAILABLE"));
            as(token).contentType("application/json").body(question("Valid").replace("doc-summary", "coffee")).when()
                    .post(RAG + "/query").then().statusCode(404).body("code", equalTo("NOT_FOUND"));
            as(token).contentType("application/json").body("{}").when().post(RAG + "/query").then().statusCode(400);
        });
    }

    @Test
    void listsWhatTheEngineHas() {
        given().when().get(RAG + "/usecases").then().statusCode(200)
                .body("useCases[0].id", equalTo("doc-summary")).body("useCases[0].tags[0]", equalTo("short"))
                .body("useCases[0].exampleQuestion", equalTo("What is it about?"));
        given().when().get(RAG + "/flows").then().statusCode(200).body("flows[0]", equalTo("simple-qa"));
    }

    @Test
    void longWorkIsAJob() {
        TestUser.with("rag-jobs", List.of("ADMIN", "ANALYST"), token -> {
            as(token).when().post(RAG + "/scenarios/flowgraph-smoke/runs").then().statusCode(202)
                    .body("type", equalTo("RAG_SCENARIO")).header("Location", containsString("/jobs/"));
            as(token).contentType("application/json").body("{\"collection\":\"notes\",\"fileIds\":[\"999999999\"]}").when()
                    .post(RAG + "/indexing").then().statusCode(400).body("details[0].field", equalTo("fileIds"));
        });
    }

    @Test
    void conversationsSayThatThereIsNoMemory() {
        given().when().get(RAG + "/conversations").then().statusCode(409)
                .body("code", equalTo("CAPABILITY_NOT_SUPPORTED"));
        given().when().get(RAG + "/conversations/s1").then().statusCode(200)
                .body("exists", equalTo(false)).body("memoryConfigured", equalTo(false));
        given().when().get(RAG + "/conversations/s1/messages").then().statusCode(200)
                .body("total", equalTo(2)).body("messages[0].content", equalTo("Hello"));
        given().when().get(RAG + "/conversations/s1/messages?limit=501").then().statusCode(400);
    }

    @Test
    void readsTheRunLogs() {
        given().when().get(RAG + "/run-logs").then().statusCode(200)
                .body("items[0].id", equalTo("a.md")).body("items[0]", not(hasKey("entries")));
        given().when().get(RAG + "/run-logs/a.md").then().statusCode(200).body("entries[0].message", equalTo("Hi"));
        given().when().get(RAG + "/run-logs/a.md/raw").then().statusCode(200).contentType("text/plain")
                .body(equalTo("# doc-summary"));
        given().when().get(RAG + "/run-logs/a.md/analysis").then().statusCode(200).body("model", equalTo("llama3.2:3b"));
        given().when().get(RAG + "/run-logs/b.md").then().statusCode(404);
        given().urlEncodingEnabled(false).when().get(RAG + "/run-logs/%2e%2e%5Csecret").then().statusCode(400);
    }

    @Test
    void theRolesFitTheWork() {
        RestAssured.given().when().get(RAG + "/usecases").then().statusCode(401);
        givenAs("VIEWER").when().get(RAG + "/usecases").then().statusCode(200);
        givenAs("VIEWER").contentType("application/json").body(RagExamples.QUERY).when().post(RAG + "/query")
                .then().statusCode(403);
        givenAs("ANALYST").when().get(RAG + "/run-logs").then().statusCode(403);
        givenAs("ANALYST").contentType("application/json").body(RagExamples.DRAFT).when().post(RAG + "/factory/drafts")
                .then().statusCode(403);
        givenAs("ANALYST").contentType("application/json").body(RagExamples.INDEXING).when().post(RAG + "/indexing")
                .then().statusCode(403);
        givenAs("AUDITOR").when().get(RAG + "/run-logs").then().statusCode(200);
        givenAs("AUDITOR").when().delete(RAG + "/conversations/s1").then().statusCode(403);
    }

    /** The UseCase Factory for someone who may only look and for an administrator (J8 to J10). */
    @Test
    void aUseCaseIsPublishedAndTakenBack() {
        UseCaseFactoryPort factory = Mockito.mock(UnavailableUseCaseFactory.class);
        QuarkusMock.installMockForType(factory, UseCaseFactoryPort.class);
        Mockito.when(factory.publications()).thenReturn(List.of(
                new FactoryPublished.Entry("notes", "My notes", "Document", "Available", "Compose", "QDRANT")));
        Mockito.when(factory.publish(Mockito.any(), Mockito.any())).thenReturn(Map.of("useCaseId", "pump-report"));
        Mockito.when(factory.deletion("notes")).thenReturn(
                new FactoryPublished.Deletion("notes", "My notes", "r1", List.of("collection"), List.of()));
        Mockito.when(factory.deletion("coffee")).thenThrow(new NotFoundException("No eligible publication."));
        Mockito.when(factory.cleanup("notes")).thenReturn(new FactoryPublished.Cleanup("Deleted", Map.of("q", "Removed"),
                null));
        FactoryPublished.ScriptState script = new FactoryPublished.ScriptState("notes", "My notes", "r2", "python", "a.py",
                "r1", "python", null);
        Mockito.when(factory.script("notes")).thenReturn(script);
        Mockito.when(factory.changeScript(Mockito.eq("notes"), Mockito.any(), Mockito.any())).thenReturn(script);
        String all = RAG + "/factory/publications";
        TestUser.with("rag-factory", List.of("ADMIN", "ANALYST", "VIEWER"), token -> {
            for (String wrong : List.of("{}", "{\"fileIds\":[]}", "{\"files\":[{\"fileId\":\"7\",\"path\":\"../a.md\"}]}",
                    "{\"fileIds\":[\"7\"],\"files\":[{\"fileId\":\"8\"}]}")) {
                as(token).contentType("application/json").body(wrong).when().post(RAG + "/factory/drafts").then()
                        .statusCode(400).body("details[0].message", startsWith("must"));
            }
            as(token).when().get(all).then().statusCode(200).body("publications[0].mode", equalTo("Compose"));
            String job = as(token).contentType("application/json").body(RagExamples.PUBLISH_RECIPE).when().post(all).then()
                    .statusCode(202).body("type", equalTo("RAG_INDEXING")).extract().header("Location");
            assertTrue(job.contains("/jobs/"));
            as(token).when().get(all + "/notes/deletion").then().statusCode(200).body("revision", equalTo("r1"));
            as(token).when().get(all + "/coffee/deletion").then().statusCode(404);
            as(token).contentType("application/json").body("{\"confirm\":\"notes\",\"revision\":\"r1\"}").when()
                    .post(all + "/notes/deactivation").then().statusCode(204);
            as(token).when().post(all + "/notes/cleanup").then().statusCode(200).body("steps.q", equalTo("Removed"));
            as(token).when().get(all + "/notes/script").then().statusCode(200).body("enableApi", equalTo(false));
            as(token).contentType("application/json").body(RagExamples.SCRIPT_CHANGE).when().post(all + "/notes/script")
                    .then().statusCode(200);
            as(token).contentType("application/json").body(RagExamples.SCRIPT_ROLLBACK).when()
                    .post(all + "/notes/script/rollback").then().statusCode(200);
            Mockito.doThrow(new ValidationFailedException("Request is invalid",
                    List.of(new ErrorDetail("recipe", "Does not fit")))).when(factory).checkRecipe(Mockito.any());
            as(token).contentType("application/json").body(RagExamples.RECIPE).when().post(RAG + "/factory/recipes/check")
                    .then().statusCode(200).body("valid", equalTo(false)).body("message", equalTo("Does not fit"));
            as(token).contentType("application/json").body(RagExamples.PUBLISH_RECIPE).when().post(all)
                    .then().statusCode(400);
        });
        Mockito.verify(factory).deactivate("notes", "notes", "r1");
        Mockito.verify(factory).changeScript("notes", "9a3e71", null);
        givenAs("ANALYST").contentType("application/json").body(RagExamples.PUBLISH).when().post(all).then().statusCode(403);
        givenAs("ANALYST").when().post(all + "/notes/cleanup").then().statusCode(403);
    }

    /** The file of a tool is a file of the user, and only the owner can ask about it (J11). */
    @Test
    void whatAToolMakesIsInTheFiles() {
        TestUser.with("rag-tools", List.of("ADMIN", "ANALYST", "VIEWER"), token -> {
            as(token).when().get(RAG + "/tools").then().statusCode(200).body("tools[0].id", equalTo("generate-midi-file"));
            String ref = as(token).contentType("application/json")
                    .body("{\"parameters\":{\"fileName\":\"song.mid\",\"contentBase64\":\"AQI=\"}}").when()
                    .post(RAG + "/tools/save-midi-file/runs").then().statusCode(200).extract().path("ref");
            String file = "/api/v1/files/" + ref.substring("file:".length());
            as(token).when().get(file).then().statusCode(200).body("fileName", equalTo("song.mid"))
                    .body("sizeBytes", equalTo(2));
            as(token).contentType("application/json").body("{\"parameters\":{\"contentBase64\":\"?\"}}").when()
                    .post(RAG + "/tools/save-midi-file/runs").then().statusCode(400);
            as(token).contentType("application/json").body(question("file:999999999")).when().post(RAG + "/query").then()
                    .statusCode(404);
            as(token).when().delete(file).then().statusCode(204);
        });
        givenAs("ANALYST").contentType("application/json").body(RagExamples.TOOL_RUN).when()
                .post(RAG + "/tools/generate-midi-file/runs").then().statusCode(403);
    }
}
