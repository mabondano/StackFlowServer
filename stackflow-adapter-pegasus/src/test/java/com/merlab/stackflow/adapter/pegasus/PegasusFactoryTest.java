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

import com.merlab.stackflow.domain.error.CapabilityNotSupportedException;
import com.merlab.stackflow.domain.error.ConflictException;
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
        engine = new PegasusEngine(server, Executors.newCachedThreadPool());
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
        return new PegasusFactory(engine).publish(NOTES, List.of(file("a.txt", "one"), file("\u00e4.md", "three")), null);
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
}
