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
package com.merlab.stackflow.adapter.modelforge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.error.EngineNotInstalledException;
import com.merlab.stackflow.domain.error.EngineUnavailableException;
import com.merlab.stackflow.domain.error.UpstreamTimeoutException;
import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.domain.ml.ForgeModel;
import com.merlab.stackflow.domain.ml.ForgeStatus;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link ModelForgeRemoteAdapter} against a simulated Mac mini: an HTTP server of the JDK. */
class ModelForgeRemoteAdapterTest {

    private static final String KEY = "the-key-of-the-test";

    private final ExecutorService threads = Executors.newCachedThreadPool();
    private final AtomicInteger calls = new AtomicInteger();
    private final CountDownLatch end = new CountDownLatch(1);
    private HttpServer macMini;
    private String url;
    private volatile String health = "{\"status\":\"UP\",\"version\":\"0.1.0\"}";
    private volatile String models = "[]";
    private volatile boolean slow;

    @BeforeEach
    void start() throws IOException {
        macMini = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        macMini.createContext("/", this::answer);
        macMini.setExecutor(threads);
        macMini.start();
        url = "http://localhost:" + macMini.getAddress().getPort();
    }

    @AfterEach
    void stop() {
        end.countDown();
        macMini.stop(0);
        threads.shutdownNow();
    }

    private void answer(HttpExchange call) throws IOException {
        calls.incrementAndGet();
        if (slow) {
            try {
                end.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        boolean allowed = KEY.equals(call.getRequestHeaders().getFirst("X-API-Key"));
        String path = call.getRequestURI().getPath();
        String text = "/health".equals(path) ? health : "/models".equals(path) ? models : "";
        byte[] body = text.getBytes(StandardCharsets.UTF_8);
        call.sendResponseHeaders(!allowed ? 401 : text.isEmpty() ? 404 : 200, body.length == 0 ? -1 : body.length);
        if (body.length > 0) {
            call.getResponseBody().write(body);
        }
        call.close();
    }

    private static ModelForgeRemoteAdapter adapter(String url, String key) {
        return new ModelForgeRemoteAdapter(() -> Optional.ofNullable(url), () -> Optional.ofNullable(key),
                Duration.ofSeconds(1));
    }

    private static String unavailable(ModelForgeRemoteAdapter adapter) {
        return assertThrows(EngineUnavailableException.class, adapter::models).getMessage();
    }

    @Test
    void readsTheStatus() {
        ForgeStatus status = adapter(url + "/", KEY).status();
        assertTrue(status.installed());
        assertTrue(status.reachable());
        assertEquals("0.1.0", status.version());
        assertNull(status.message());
    }

    @Test
    void readsTheCards() {
        models = """
                [{"name":"text-to-sql","version":2,"task":"Questions to SQL","status":"READY","baseModel":"base",
                  "method":"LoRA","format":"safetensors","sizeBytes":5000000000,"trainedAt":"2026-12-10T18:00:00Z",
                  "dataset":"sample.jsonl","metrics":{"validSql":0.93,"questions":200},"usedBy":["PegasusRAG"],
                  "notes":"first","somethingNew":true},
                 {"name":"tiny","task":"Try out","status":"EXPERIMENT"}]""";
        assertEquals(List.of(
                new ForgeModel("text-to-sql", 2, "Questions to SQL", "READY", "base", "LoRA", "safetensors", 5000000000L,
                        "2026-12-10T18:00:00Z", "sample.jsonl", Map.of("validSql", 0.93, "questions", 200.0),
                        List.of("PegasusRAG"), "first"),
                new ForgeModel("tiny", null, "Try out", "EXPERIMENT", null, null, null, null, null, null, null, null,
                        null)),
                adapter(url, KEY).models());
    }

    @Test
    void namesTheBrokenCard() {
        models = "[{\"name\":\"a\",\"task\":\"b\",\"status\":\"READY\"},{\"name\":\"c\",\"status\":\"READY\"}]";
        assertEquals("Model 2 of ModelForge cannot be read: task is missing", unavailable(adapter(url, KEY)));
        models = "[{\"name\":\"a\",\"task\":\"b\",\"status\":\"DONE\"}]";
        assertEquals("Model 1 of ModelForge cannot be read: status must be one of [EXPERIMENT, READY, RETIRED]",
                unavailable(adapter(url, KEY)));
        models = "[{\"name\":\"a\",\"task\":\"b\",\"status\":\"READY\",\"metrics\":{\"good\":\"very\"}}]";
        assertEquals("Model 1 of ModelForge cannot be read: metrics.good must be a number",
                unavailable(adapter(url, KEY)));
    }

    @Test
    void refusesAnythingElseThanAList() {
        models = "{}";
        assertEquals("ModelForge did not send a list of models", unavailable(adapter(url, KEY)));
        models = "<html>";
        assertEquals("ModelForge did not send JSON", unavailable(adapter(url, KEY)));
        assertEquals("ModelForge answered with HTTP 404", unavailable(adapter(url + "/other", KEY)));
    }

    @Test
    void saysThatTheKeyIsWrongWithoutShowingIt() {
        assertEquals("ModelForge does not accept the key in stackflow.modelforge.apiKey",
                unavailable(adapter(url, "wrong")));
        assertEquals("ModelForge does not accept the key in stackflow.modelforge.apiKey",
                adapter(url, null).status().message());
    }

    @Test
    void withoutAnAddressItIsNotInstalled() {
        ModelForgeRemoteAdapter adapter = adapter(null, null);
        assertFalse(adapter.status().installed());
        assertEquals(HealthState.NOT_INSTALLED, adapter.health().state());
        assertThrows(EngineNotInstalledException.class, adapter::models);
    }

    @Test
    void aWrongAddressIsNotRepeatedInTheMessage() {
        assertEquals("stackflow.modelforge.url or stackflow.modelforge.apiKey is not valid",
                unavailable(adapter("ftp://secret host", KEY)));
    }

    @Test
    void aMacMiniThatIsOffIsDownAndNotAFailureOfTheCall() {
        macMini.stop(0);
        ForgeStatus status = adapter(url, KEY).status();
        assertTrue(status.installed());
        assertFalse(status.reachable());
        assertEquals("ModelForge cannot be reached", status.message());
        assertEquals(HealthState.DOWN, adapter(url, KEY).health().state());
    }

    @Test
    void doesNotWaitForeverForTheAnswer() {
        slow = true;
        assertThrows(UpstreamTimeoutException.class, adapter(url, KEY)::models);
        assertEquals("ModelForge did not answer in time", adapter(url, KEY).status().message());
    }

    @Test
    void theHealthIsRememberedForAWhileButTheStatusIsAlwaysNew() {
        ModelForgeRemoteAdapter adapter = adapter(url, KEY);
        assertEquals(HealthState.UP, adapter.health().state());
        assertEquals(HealthState.UP, adapter.health().state());
        assertEquals(1, calls.get());
        health = "{\"status\":\"DOWN\"}";
        assertFalse(adapter.status().reachable());
        assertEquals(2, calls.get());
        assertEquals(HealthState.DOWN, adapter.health().state());
        assertEquals(2, calls.get());
    }
}
