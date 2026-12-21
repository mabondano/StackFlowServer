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
import com.merlab.stackflow.contract.rag.RagExamples;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * {@code /rag} with the real PegasusRAG and the real Mac mini (J2.5). Only with {@code -Dstackflow.it.pegasus=true}: Ollama
 * and Docker must run there. What a model answers is not checked, only that it answers.
 */
@EnabledIfSystemProperty(named = "stackflow.it.pegasus", matches = "true")
class PegasusIT extends AbstractExampleIT {

    private static final String RAG = ApiPaths.API_BASE + ApiPaths.Rag.RESOURCE;

    private static final String JOBS = ApiPaths.API_BASE + ApiPaths.Jobs.RESOURCE;
    private static final int LONGEST_SECONDS = 300;
    private static final String QUESTION = "\u00bfCada cu\u00e1ntos d\u00edas se cambia el filtro de la bomba B?";

    /** As a job, because a model needs longer than a test waits for an answer. */
    static JsonNode ask(String question) throws Exception {
        String job = read(202, sendJson("POST", JOBS, "{\"type\":\"RAG_QUERY\",\"payload\":" + question + "}"))
                .get("jobId").asText();
        return end(job);
    }

    static JsonNode end(String job) throws Exception {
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
    void itWorks() throws Exception {
        assertEquals("UP", read(200, sendJson("POST", ApiPaths.API_BASE + "/admin/pegasus/reload", "{}"))
                .get("status").asText());
        assertEquals("UP", read(200, get(ApiPaths.API_BASE + "/info")).at("/engines/pegasus").asText());
        JsonNode useCases = read(200, get(RAG + "/usecases")).get("useCases");
        assertTrue(useCases.size() > 60);
        assertTrue(useCases.toString().contains("\"exampleQuestion\":\"What is MerLabRAG?\""), useCases.toString());
        assertEquals(3, read(200, get(RAG + "/flows")).get("flows").size());
        String question = "{\"useCaseId\":\"simple-qa\",\"sessionId\":\"it\",\"userInput\":\"What is RAG?\"}";
        assertTrue(read(200, sendJson("POST", RAG + "/query", question)).get("valid").asBoolean());
    }

    @ParameterizedTest
    @ValueSource(strings = {RagExamples.QUERY, RagExamples.QUERY_LIVE})
    void theModelsAnswerTheExamples(String question) throws Exception {
        JsonNode answer = ask(question);
        assertFalse(answer.get("finalOutput").asText().isBlank(), answer.toString());
        JsonNode log = read(200, get(RAG + "/run-logs?limit=1")).get("items").get(0);
        assertEquals(answer.get("useCaseId").asText(), log.get("useCaseId").asText());
    }

    /** The steps of the run are also events of its job (J3.2). */
    @Test
    void aClientMayWaitForTheAnswer() throws Exception {
        HttpResponse<String> answer = sendJson("POST", RAG + "/query", RagExamples.QUERY_LIVE);
        JsonNode result = read(200, answer);
        assertTrue(result.get("valid").asBoolean(), result.toString());
        assertTrue(result.at("/trace/events").size() > 1, result.toString());
        String job = answer.headers().firstValue("Location").orElseThrow().replaceAll(".*/", "");
        assertTrue(read(200, get(JOBS + "/" + job + "/events")).findValuesAsText("node").contains("llm-generation"));
        JsonNode file = read(201, sendJson("POST", RAG + "/runs/" + job + "/export", RagExamples.EXPORT_FILE));
        String stored = ApiPaths.API_BASE + "/files/" + file.get("ref").asText().substring("file:".length());
        assertEquals("pump answer.json", read(200, get(stored)).get("fileName").asText());
        assertEquals(204, send("DELETE", stored).statusCode());
    }

    /** One or two of each family (J4.2). Those that read files of the user are not here: the files are not ours. */
    @ParameterizedTest
    @CsvSource({"doc-summary, The pump runs at 1500 rpm.", "m73-manuales-bomba, Compare the manuals.",
        "midi-progression, C Am F G", "music-arrangement-live, Arrange C Am F G as a calm pop song.",
        "m58a-ext-text-to-audio-tone, A4", "source-migration-smoke, smoke"})
    void everyFamilyAnswers(String useCase, String input) throws Exception {
        JsonNode answer = ask("{\"useCaseId\":\"" + useCase + "\",\"sessionId\":\"it\",\"userInput\":\"" + input + "\"}");
        assertFalse(answer.get("finalOutput").asText().isBlank(), answer.toString());
    }

    /** The log of a run as a list entry, as text and analysed; PegasusRAG has no conversations to show (J4.3). */
    @Test
    void theLogOfARunCanBeRead() throws Exception {
        ask(RagExamples.QUERY);
        String log = RAG + "/run-logs/" + read(200, get(RAG + "/run-logs?limit=1")).at("/items/0/id").asText();
        assertEquals("doc-summary", read(200, get(log)).get("useCaseId").asText());
        assertEquals("doc-summary", read(200, get(log + "/analysis")).get("useCaseId").asText());
        assertEquals(200, get(log + "/raw").statusCode());
        assertEquals("MEMORY_NOT_CONFIGURED", read(200, get(RAG + "/conversations/it")).get("state").asText());
        assertEquals(409, get(RAG + "/conversations").statusCode());
        assertEquals(200, get(RAG + "/conversations/it/messages").statusCode());
        assertEquals(409, send("DELETE", RAG + "/conversations/it").statusCode());
    }

    /** Two manuals become a use case that knows what is in them (J4.4). It stays, as an example. */
    @Test
    void filesBecomeAUseCase() throws Exception {
        String id = "ejemplo-manuales-bomba";
        if (!read(200, get(RAG + "/usecases")).toString().contains(id)) {
            String body = "{\"collection\":\"" + id + "\",\"fileIds\":[\"" + upload("rag/bomba-manual-a.md", "text/markdown")
                    + "\",\"" + upload("rag/bomba-manual-b.md", "text/markdown") + "\"],\"options\":{\"title\":"
                    + "\"Ejemplo: manuales de dos bombas\",\"exampleQuestion\":\"" + QUESTION + "\"}}";
            JsonNode job = end(read(202, sendJson("POST", RAG + "/indexing", body)).get("jobId").asText());
            assertEquals(2, job.get("documents").size(), job.toString());
        }
        JsonNode answer = ask("{\"useCaseId\":\"" + id + "\",\"sessionId\":\"it\",\"userInput\":\"" + QUESTION + "\"}");
        assertFalse(answer.get("finalOutput").asText().isBlank(), answer.toString());
        long again = upload("rag/bomba-manual-a.md", "text/markdown");
        assertEquals(409, sendJson("POST", RAG + "/indexing", "{\"collection\":\"" + id + "\",\"fileIds\":[\"" + again
                + "\"]}").statusCode());
        delete(ApiPaths.API_BASE + "/files", again);
    }

    /** Documents are read and nothing is published (J7). */
    @Test
    void documentsAreAnalyzedBeforeTheyArePublished() throws Exception {
        JsonNode catalog = read(200, get(RAG + "/factory/catalog"));
        assertTrue(catalog.get("publishing").asBoolean(), catalog.toString());
        assertTrue(catalog.get("templates").findValuesAsText("id").contains("document.compose:v1"), catalog.toString());
        assertTrue(catalog.get("operations").size() > 20, catalog.toString());
        int before = read(200, get(RAG + "/usecases")).get("useCases").size();
        long a = upload("rag/bomba-manual-a.md", "text/markdown");
        long b = upload("rag/bomba-manual-b.md", "text/markdown");
        JsonNode draft = read(201, sendJson("POST", RAG + "/factory/drafts",
                "{\"fileIds\":[\"" + a + "\",\"" + b + "\"]}"));
        assertTrue(draft.get("publishable").asBoolean(), draft.toString());
        assertTrue(draft.get("index").asText().contains("bomba-manual-a.md"), draft.toString());
        assertEquals(2, draft.get("documents").size(), draft.toString());
        assertTrue(draft.at("/documents/0/sections").asInt() > 0, draft.toString());
        assertEquals(before, read(200, get(RAG + "/usecases")).get("useCases").size());
        JsonNode folders = read(201, sendJson("POST", RAG + "/factory/drafts", "{\"files\":[{\"fileId\":\"" + a
                + "\",\"path\":\"a/manual.md\"},{\"fileId\":\"" + b + "\",\"path\":\"b/manual.md\"}]}"));
        assertEquals(java.util.List.of("a/manual.md", "b/manual.md"),
                folders.get("documents").findValuesAsText("path").stream().sorted().toList(), folders.toString());
        assertEquals(400, sendJson("POST", RAG + "/factory/drafts", "{\"fileIds\":[\"999999999\"]}").statusCode());
        delete(ApiPaths.API_BASE + "/files", a);
        delete(ApiPaths.API_BASE + "/files", b);
    }

    /** The library checks its databases itself. */
    @ParameterizedTest
    @ValueSource(strings = {"qdrant-live-smoke", "pgvector-live-smoke", "neo4j-live-smoke", "redis-memory-live-smoke"})
    void theDatabasesAnswer(String useCase) throws Exception {
        JsonNode answer = ask("{\"useCaseId\":\"" + useCase + "\",\"sessionId\":\"it\",\"userInput\":\"smoke\"}");
        assertTrue(answer.get("valid").asBoolean(), answer.toString());
        assertFalse(answer.get("finalOutput").asText().contains("NOT_AVAILABLE"), answer.toString());
    }
}
