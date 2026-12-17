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
package com.merlab.stackflow.adapter.pegasus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.domain.error.CapabilityNotSupportedException;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.rag.FactoryCatalog;
import com.merlab.stackflow.domain.rag.FactoryDraft;
import com.merlab.stackflow.domain.rag.FactoryPublication;
import com.merlab.stackflow.domain.rag.FactoryPublished;
import com.merlab.stackflow.domain.rag.RagDocument;
import com.merlab.stackflow.domain.rag.RagIndexing;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** {@link PegasusFactory} with a MiniServer made here (J4.4); the real one is asked in {@code PegasusIT}. */
class PegasusFactoryTest {

    private static final String READY = "{\"minioConfigured\":true,\"publicationConfigured\":true}";
    private static final RagIndexing NOTES = new RagIndexing("notes", List.of("7", "8"), false,
            Map.of("title", "My notes", "exampleQuestion", "Why?"));

    private final Map<String, byte[]> received = new ConcurrentHashMap<>();
    private final Map<String, String> types = new HashMap<>();
    private PegasusEngine engine;
    private HttpServer server;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.start();
        engine = new PegasusEngine(server, Executors.newCachedThreadPool(), null);
    }

    @AfterEach
    void stop() {
        engine.stop();
    }

    private void answer(String path, int status, String body) {
        server.createContext("/user-factory/" + path, exchange -> {
            try (exchange) {
                types.put(path, String.valueOf(exchange.getRequestHeaders().getFirst("Content-Type")));
                received.put(path, exchange.getRequestBody().readAllBytes());
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(status, bytes.length);
                exchange.getResponseBody().write(bytes);
            }
        });
    }

    private Map<String, Object> publish() {
        return new PegasusFactory(() -> engine).publish(NOTES,
                List.of(file("a.txt", "one"), file("\u00e4.md", "three")), null);
    }

    private static RagDocument file(String name, String text) {
        return new RagDocument(name, text.length(), () -> new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void theFilesBecomeAUseCase() {
        answer("catalog", 200, READY);
        answer("analyze", 200, "{\"draftId\":\"d1\",\"documents\":["
                + "{\"path\":\"a.txt\",\"sections\":1,\"warnings\":[\"w\"]}]}");
        answer("publish", 200, "{\"published\":true,\"useCaseId\":\"notes\",\"target\":\"QDRANT\",\"collection\":\"c1\"}");

        assertEquals(Map.of("useCaseId", "notes", "draftId", "d1", "target", "QDRANT", "collection", "c1", "documents",
                List.of(Map.of("path", "a.txt", "sections", 1, "warnings", List.of("w")))), publish());

        ByteBuffer upload = ByteBuffer.wrap(received.get("analyze"));
        byte[] list = new byte[upload.getInt()];
        upload.get(list);
        assertEquals("{\"mode\":\"minio\",\"files\":[{\"path\":\"a.txt\",\"size\":3},{\"path\":\"\u00e4.md\",\"size\":5}]}",
                new String(list, StandardCharsets.UTF_8));
        assertEquals("onethree", StandardCharsets.UTF_8.decode(upload).toString());
        assertEquals("{\"approved\":true,\"draftId\":\"d1\",\"useCaseId\":\"notes\",\"title\":\"My notes\","
                + "\"target\":\"QDRANT\",\"exampleQuestion\":\"Why?\"}",
                new String(received.get("publish"), StandardCharsets.UTF_8));
        assertEquals("application/vnd.pegasus.documents", types.get("analyze"));
        assertEquals("application/vnd.pegasus.publish+json", types.get("publish"));
    }

    @Test
    void theCatalogSaysWhatThereIs() {
        answer("catalog", 200, """
                {"minioConfigured":true,"publicationConfigured":false,"compose":{"templateId":"c","maxSteps":20,
                 "operations":[{"id":"o","inputType":"a","outputType":"b","requiredParameters":["p"],
                  "optionalParameters":[]}],"scriptContracts":[{"inputType":"a","outputType":"a"}]},
                 "scriptLanguages":[{"id":"python","label":"Python","suffix":".py"}],
                 "templates":[{"id":"t","family":"Music","installed":true,"localInventory":false}]}""");
        assertEquals(new FactoryCatalog(false, List.of(new FactoryCatalog.Template("t", "Music", true, false),
                new FactoryCatalog.Template("c", "Document", true, true)), 20,
                List.of(new FactoryCatalog.Operation("o", "a", "b", List.of("p"), List.of())),
                List.of(new FactoryCatalog.Language("python", "Python", ".py")), List.of("a")),
                new PegasusFactory(() -> engine).catalog());
    }

    /** Without MinIO the files can still be analyzed, but PegasusRAG does not keep them. */
    @Test
    void aDraftIsOnlyPublishableIfItIsKept() {
        answer("catalog", 200, "{\"minioConfigured\":false,\"publicationConfigured\":true}");
        answer("analyze", 200, """
                {"draftId":"d1","index":"# I","documents":[{"path":"a.txt","sections":0,"warnings":["w"],
                 "references":[{"href":"b.md","target":null,"status":"MISSING"}]}]}""");
        FactoryDraft draft = new PegasusFactory(() -> engine).draft(List.of(file("a.txt", "one")));
        assertEquals(new FactoryDraft("d1", false, "# I", List.of(new FactoryDraft.Document("a.txt", 0, List.of("w"),
                List.of(new FactoryDraft.Reference("b.md", null, "MISSING"))))), draft);
        assertTrue(new String(received.get("analyze"), StandardCharsets.UTF_8).contains("\"mode\":\"local\""));
    }

    @Test
    void withoutMinioThereIsNoPlaceForFiles() {
        answer("catalog", 200, "{\"minioConfigured\":false,\"publicationConfigured\":true}");
        assertThrows(CapabilityNotSupportedException.class, this::publish);
    }

    @Test
    void theReasonOfARefusalIsKept() {
        answer("catalog", 200, READY);
        answer("analyze", 200, "{\"draftId\":\"d1\"}");
        answer("publish", 409, "{\"error\":\"This ID is reserved until cleanup completes.\"}");
        assertEquals("This ID is reserved until cleanup completes.",
                assertThrows(ConflictException.class, this::publish).getMessage());
    }

    private static final FactoryPublication.Script SCRIPT = new FactoryPublication.Script("python", "a.py",
            "def execute(x): return x", "timeline", "timeline", false, false, false);

    private JsonNode sent(String path) throws IOException {
        return new ObjectMapper().readTree(received.get(path));
    }

    private PegasusFactory factory() {
        return new PegasusFactory(() -> engine);
    }

    private static FactoryPublication.Step step(String operation) {
        return new FactoryPublication.Step(operation, null, null);
    }

    private static FactoryPublication publication(List<FactoryPublication.Step> recipe,
            List<FactoryPublication.Script> scripts) {
        return new FactoryPublication("d1", "notes", "My notes", null, null, null, recipe, scripts);
    }

    /** What is in the request decides the template (J8.2, J9.1, J10). */
    @Test
    void aDraftIsPublished() throws IOException {
        answer("catalog", 200, READY);
        answer("publish", 200, "{\"useCaseId\":\"notes\",\"templateId\":\"t\",\"target\":\"QDRANT\",\"collection\":\"c\"}");
        assertEquals(Map.of("draftId", "d1", "useCaseId", "notes", "templateId", "t", "target", "QDRANT", "collection", "c"),
                factory().publish(publication(null, null), null));
        assertEquals("document.corpus-qa:v1", sent("publish").get("templateId").asText());

        factory().publish(publication(List.of(step("document.qa:v1"), new FactoryPublication.Step(null, null, SCRIPT)),
                null),
                null);
        assertEquals("document.compose:v1", sent("publish").get("templateId").asText());
        assertEquals("{\"operationId\":\"document.qa:v1\",\"parameters\":{}}", sent("publish").at("/recipe/0").toString());
        assertEquals(8, sent("publish").at("/recipe/1/script").size());

        factory().publish(publication(null, List.of(SCRIPT)), null);
        assertEquals("document.research-report:v1", sent("publish").get("templateId").asText());
        assertEquals("a.py", sent("publish").get("groovyScriptName").asText());
        assertFalse(sent("publish").has("scriptGrants"));

        factory().publish(publication(null, List.of(SCRIPT, new FactoryPublication.Script("python", "b.py", "x", null, null,
                true, true, false))), null);
        assertEquals("[\"report.evidence.read:v1\"]", sent("publish").at("/scriptChain/1/grants").toString());
        FactoryPublication bound = publication(null, List.of(SCRIPT,
                new FactoryPublication.Script("python", "b.py", "x", null, null, false, false, true)));
        assertThrows(ValidationFailedException.class, () -> factory().publish(bound, null));
    }

    /** The library itself checks it (J9.2). */
    @Test
    void aRecipeIsChecked() {
        factory().checkRecipe(List.of(step("document.qa:v1"), step("document.summarize-evidence:v1"),
                step("output.export-markdown:v1")));
        for (List<FactoryPublication.Step> wrong : List.of(
                List.of(step("output.export-markdown:v1"), step("document.qa:v1")), List.of(step("coffee")),
                List.of(step(null)),
                List.of(step("document.qa:v1"), new FactoryPublication.Step(null, null,
                        new FactoryPublication.Script("cobol", "a.cob", "x", "timeline", "timeline", false, false,
                                false))))) {
            ValidationFailedException refused = assertThrows(ValidationFailedException.class,
                    () -> factory().checkRecipe(wrong));
            assertFalse(refused.details().get(0).message().isBlank());
        }
    }

    @Test
    void aPublicationIsListedAndTakenBack() throws IOException {
        answer("publications", 200, """
                {"registryStatus":"Available","useCases":[
                 {"id":"simple-qa","title":"QA","origin":"Built-in","status":"Available"},
                 {"id":"notes","title":"My notes","family":"Document","origin":"UserFactory Published",
                  "status":"Available","mode":"Compose","retrieval":"QDRANT"}]}""");
        assertEquals(List.of(new FactoryPublished.Entry("notes", "My notes", "Document", "Available", "Compose", "QDRANT")),
                factory().publications());
        answer("deletion-preview", 200, """
                {"confirmed":false,"deleted":false,"preview":{"id":"notes","title":"My notes","revision":"r1",
                 "cleanupCandidates":["collection"],"retained":["logs"]}}""");
        assertEquals(new FactoryPublished.Deletion("notes", "My notes", "r1", List.of("collection"), List.of("logs")),
                factory().deletion("notes"));
        answer("deactivate", 200, "{}");
        factory().deactivate("notes", "notes", "r1");
        assertEquals("{\"useCaseId\":\"notes\",\"typedId\":\"notes\",\"revision\":\"r1\"}", sent("deactivate").toString());
        answer("cleanup", 200, "{\"status\":\"Deleted\",\"steps\":{\"qdrant\":\"Removed\"},\"failedStep\":null}");
        assertEquals(new FactoryPublished.Cleanup("Deleted", Map.of("qdrant", "Removed"), null), factory().cleanup("notes"));
    }

    @Test
    void whatIsNotThereIsNotFound() {
        answer("deletion-preview", 404, "{\"error\":\"No eligible publication.\"}");
        assertEquals("No eligible publication.",
                assertThrows(NotFoundException.class, () -> factory().deletion("coffee")).getMessage());
        answer("publications", 200, "{\"registryStatus\":\"Not configured\",\"useCases\":[]}");
        assertThrows(CapabilityNotSupportedException.class, () -> factory().publications());
    }

    /** J10.2. */
    @Test
    void theScriptOfAReportChangesAndComesBack() throws IOException {
        answer("catalog", 200, """
                {"scriptReports":[{"id":"notes","title":"My notes","current":"r2","scriptName":"b.py","previous":"r1",
                 "language":"python","previousLanguage":"groovy","apiEnabled":true,"scriptGrants":""},
                 {"id":"plain","title":"Plain","current":"","previous":"","language":"groovy"}]}""");
        FactoryPublished.ScriptState now = new FactoryPublished.ScriptState("notes", "My notes", "r2", "python", "b.py",
                "r1",
                "groovy", "");
        assertEquals(now, factory().script("notes"));
        answer("script-revision", 200, "{\"id\":\"notes\",\"title\":\"My notes\",\"current\":\"r1\",\"previous\":\"r2\"}");
        assertEquals("r1", factory().changeScript("notes", "r2", null).revision());
        assertEquals("{\"useCaseId\":\"notes\",\"expectedRevision\":\"r2\",\"expectedLanguage\":\"python\","
                + "\"rollback\":true,\"expectedGrants\":\"\"}", sent("script-revision").toString());
        factory().changeScript("notes", "r2", SCRIPT);
        assertEquals("a.py", sent("script-revision").get("groovyScriptName").asText());
        assertThrows(ConflictException.class, () -> factory().changeScript("notes", "r1", null));
        assertThrows(ConflictException.class, () -> factory().changeScript("plain", "", null));
        assertThrows(NotFoundException.class, () -> factory().script("coffee"));
    }
}
