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
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.rag.RagExamples;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/**
 * The UseCase Factory with the real PegasusRAG (J8 to J11): each test makes a use case of its own and removes it again. The
 * scripts need Docker and the three worker images.
 */
@EnabledIfSystemProperty(named = "stackflow.it.pegasus", matches = "true")
class PegasusFactoryIT extends AbstractExampleIT {

    private static final String RAG = ApiPaths.API_BASE + ApiPaths.Rag.RESOURCE;
    private static final String ALL = RAG + "/factory/publications";
    private static final String FILES = ApiPaths.API_BASE + "/files/";
    private static final String QUESTION = "How often is the filter of pump B changed?";
    private static final ObjectMapper JSON = new ObjectMapper();
    /** One group of passages for each document. */
    private static final String GROUPS = """
            def execute(report):
                groups = {}
                for source in report["sources"]:
                    groups.setdefault(source["path"], []).append({"id": source["id"], "locator": source["locator"]})
                return {"evidenceGroups": [{"path": path, "entries": groups[path]} for path in sorted(groups)]}
            """;

    private long a;
    private long b;
    private String draft;
    private String id;

    @BeforeEach
    void makeADraft() throws Exception {
        a = upload("rag/bomba-manual-a.md", "text/markdown");
        b = upload("rag/bomba-manual-b.md", "text/markdown");
        draft = read(201, sendJson("POST", RAG + "/factory/drafts", "{\"fileIds\":[\"" + a + "\",\"" + b + "\"]}"))
                .get("draftId").asText();
        id = "it-" + Long.toString(System.currentTimeMillis(), 36);
        id = "it-x" + id.substring("it-".length());
    }

    @AfterEach
    void removeEverything() throws Exception {
        delete(ApiPaths.API_BASE + "/files", a);
        delete(ApiPaths.API_BASE + "/files", b);
        if (published()) {
            remove();
        }
    }

    private boolean published() throws Exception {
        return read(200, get(ALL)).toString().contains("\"" + id + "\"");
    }

    private ObjectNode publication() {
        return JSON.createObjectNode().put("draftId", draft).put("useCaseId", id).put("title", "Test " + id);
    }

    private static ObjectNode script(String name, String source) {
        return JSON.createObjectNode().put("language", "python").put("name", name).put("source", source);
    }

    private void publish(ObjectNode publication) throws Exception {
        JsonNode done = PegasusIT.end(read(202, sendJson("POST", ALL, publication.toString())).get("jobId").asText());
        assertEquals(id, done.path("useCaseId").asText(), done.toString());
        assertTrue(published());
    }

    private static JsonNode ask(String useCase, String input) throws Exception {
        return PegasusIT.ask(JSON.createObjectNode().put("useCaseId", useCase).put("sessionId", "it")
                .put("userInput", input).toString());
    }

    private void ask() throws Exception {
        JsonNode answer = ask(id, QUESTION);
        assertFalse(answer.path("finalOutput").asText().isBlank(), answer.toString());
    }

    private void remove() throws Exception {
        String one = ALL + "/" + id;
        JsonNode deletion = read(200, get(one + "/deletion"));
        assertTrue(deletion.get("removes").size() > 0, deletion.toString());
        ObjectNode confirm = JSON.createObjectNode().put("confirm", "coffee").put("revision",
                deletion.get("revision").asText());
        assertEquals(400, sendJson("POST", one + "/deactivation", confirm.toString()).statusCode());
        assertEquals(204, sendJson("POST", one + "/deactivation", confirm.put("confirm", id).toString()).statusCode());
        JsonNode cleanup = read(200, sendJson("POST", one + "/cleanup", "{}"));
        assertFalse(cleanup.hasNonNull("failedStep"), cleanup.toString());
        assertFalse(published());
        assertFalse(read(200, get(RAG + "/usecases")).toString().contains("\"" + id + "\""));
    }

    /** From the draft to the last trace of it (J8). */
    @Test
    void aDraftIsPublishedAndRemoved() throws Exception {
        publish(publication().put("target", "HYBRID").put("exampleQuestion", QUESTION));
        ask();
        assertEquals(409, sendJson("POST", ALL, publication().toString()).statusCode());
        assertEquals(409, sendJson("POST", ALL + "/" + id + "/cleanup", "{}").statusCode());
        assertEquals(404, get(ALL + "/simple-qa/deletion").statusCode());
        remove();
    }

    /** Without a draft, in one call (J4.4). */
    @Test
    void filesBecomeAUseCaseAtOnce() throws Exception {
        String body = "{\"collection\":\"" + id + "\",\"fileIds\":[\"" + a + "\",\"" + b + "\"]}";
        JsonNode done = PegasusIT.end(read(202, sendJson("POST", RAG + "/indexing", body)).get("jobId").asText());
        assertEquals(2, done.get("documents").size(), done.toString());
        assertTrue(published());
        remove();
    }

    /** The steps of the Research Report, checked before (J9). */
    @Test
    void aRecipeIsCheckedAndPublished() throws Exception {
        JsonNode recipe = JSON.readTree(RagExamples.RECIPE);
        assertTrue(read(200, sendJson("POST", RAG + "/factory/recipes/check", recipe.toString())).get("valid").asBoolean());
        String half = "{\"recipe\":[" + recipe.at("/recipe/2") + "]}";
        JsonNode refused = read(200, sendJson("POST", RAG + "/factory/recipes/check", half));
        assertFalse(refused.get("valid").asBoolean());
        assertFalse(refused.get("message").asText().isBlank());
        ObjectNode publication = publication();
        publication.set("recipe", recipe.get("recipe"));
        publish(publication);
        ask();
    }

    /** J10.2. */
    @Test
    void theScriptOfAReportChangesAndComesBack() throws Exception {
        ObjectNode publication = publication();
        publication.putArray("scripts").add(script("groups.py", GROUPS));
        publish(publication);
        ask();
        String path = ALL + "/" + id + "/script";
        String first = read(200, get(path)).get("revision").asText();
        ObjectNode change = JSON.createObjectNode().put("revision", first);
        change.set("script", script("backwards.py", GROUPS.replace("sorted(groups)", "sorted(groups, reverse=True)")));
        JsonNode second = read(200, sendJson("POST", path, change.toString()));
        assertEquals("backwards.py", second.get("name").asText());
        assertEquals(first, second.get("previousRevision").asText());
        assertEquals(409, sendJson("POST", path, change.toString()).statusCode());
        ask();
        ObjectNode back = JSON.createObjectNode().put("revision", second.get("revision").asText());
        assertEquals(first, read(200, sendJson("POST", path + "/rollback", back.toString())).get("revision").asText());
    }

    /** J10.3: a script in the middle of a recipe. */
    @Test
    void aScriptIsAStepOfARecipe() throws Exception {
        ObjectNode publication = publication();
        var recipe = publication.putArray("recipe");
        recipe.addObject().put("operationId", "document.qa:v1");
        recipe.addObject().set("script", script("same.py", "def execute(value):\n    return value\n")
                .put("inputType", "cited-answer").put("outputType", "cited-answer"));
        recipe.addObject().put("operationId", "document.summarize-evidence:v1");
        recipe.addObject().put("operationId", "output.export-markdown:v1");
        JsonNode check = read(200, sendJson("POST", RAG + "/factory/recipes/check",
                JSON.createObjectNode().set("recipe", recipe).toString()));
        assertTrue(check.get("valid").asBoolean(), check.toString());
        publish(publication);
        ask();
    }

    /** J11.1. */
    @Test
    void aToolMakesAFile() throws Exception {
        assertTrue(read(200, get(RAG + "/tools")).get("tools").size() > 5);
        JsonNode made = read(200, sendJson("POST", RAG + "/tools/generate-midi-file/runs", RagExamples.TOOL_RUN));
        String file = FILES + made.get("ref").asText().substring("file:".length());
        assertEquals("audio/midi", read(200, get(file)).get("mediaType").asText());
        assertEquals(204, send("DELETE", file).statusCode());
        assertEquals(404, sendJson("POST", RAG + "/tools/coffee/runs", "{\"parameters\":{}}").statusCode());
    }

    /** PegasusRAG draws and plays a note, and reads its own files (J11.2, J11.3). */
    @Test
    void anImageAndASoundGoOutAndIn() throws Exception {
        roundTrip("m58a-ext-text-to-note-image", "A", "image/png", "m58a-ext-image-note-recognition");
        roundTrip("m58a-ext-text-to-audio-tone", "A4", "audio/wav", "m58a-ext-audio-note-recognition");
    }

    private static void roundTrip(String maker, String input, String mediaType, String reader) throws Exception {
        JsonNode made = ask(maker, input);
        JsonNode artifact = made.at("/artifacts/0");
        assertEquals("FILE", artifact.path("type").asText(), made.toString());
        String ref = artifact.get("id").asText();
        String file = FILES + ref.substring("file:".length());
        assertEquals(mediaType, read(200, get(file)).get("mediaType").asText());
        assertFalse(made.get("finalOutput").asText().contains(":\\"), made.toString());
        JsonNode seen = ask(reader, ref);
        assertTrue(seen.path("finalOutput").asText().contains("ANSWER:"), seen.toString());
        assertEquals(204, send("DELETE", file).statusCode());
    }
}
