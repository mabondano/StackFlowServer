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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.contract.job.JobEventsDTO;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/** Small client of {@code /ws/jobs/{jobId}} (D5.1) for tests and {@link JobSocketExample}; only the JDK. */
final class JobSocketClient implements WebSocket.Listener {

    /** Default Jackson: an unknown field is an error. */
    private static final ObjectMapper JSON = new ObjectMapper();

    private final BlockingQueue<String> messages = new LinkedBlockingQueue<>();
    private final CompletableFuture<String> closed = new CompletableFuture<>();
    private final StringBuilder part = new StringBuilder();
    private WebSocket socket;

    private JobSocketClient() {
    }

    /**
     * @param url     {@code http://...}, as for the REST API
     * @param headers name/value pairs
     * @throws CompletionException if the server refuses the handshake
     */
    static JobSocketClient connect(HttpClient http, String url, String... headers) {
        WebSocket.Builder builder = http.newWebSocketBuilder();
        for (int i = 0; i < headers.length; i += 2) {
            builder.header(headers[i], headers[i + 1]);
        }
        return open(builder, url);
    }

    /** As a browser does it: the token as second subprotocol. */
    static JobSocketClient connectAsBrowser(HttpClient http, String url, String token) {
        return open(http.newWebSocketBuilder().subprotocols("bearer", token), url);
    }

    private static JobSocketClient open(WebSocket.Builder builder, String url) {
        JobSocketClient client = new JobSocketClient();
        client.socket = builder.buildAsync(URI.create(url.replaceFirst("^http", "ws")), client).join();
        return client;
    }

    @Override
    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
        part.append(data);
        if (last) {
            messages.add(part.toString());
            part.setLength(0);
        }
        webSocket.request(1);
        return null;
    }

    @Override
    public CompletionStage<?> onClose(WebSocket webSocket, int code, String reason) {
        closed.complete(code + " " + reason);
        return null;
    }

    @Override
    public void onError(WebSocket webSocket, Throwable error) {
        closed.completeExceptionally(error);
    }

    /** The next message; waits up to 20 seconds. */
    JobEventsDTO next() throws InterruptedException {
        String text = nextText();
        try {
            return JSON.readValue(text, JobEventsDTO.class);
        } catch (JsonProcessingException e) {
            throw new AssertionError("Not a JobEventsDTO: " + text, e);
        }
    }

    /** The next message as it is; waits up to 20 seconds. */
    String nextText() throws InterruptedException {
        String text = messages.poll(20, TimeUnit.SECONDS);
        if (text == null) {
            throw new AssertionError("No message within 20 seconds; closed: " + closed.getNow("no"));
        }
        return text;
    }

    /** Code and reason with which the server closed the connection; waits up to 20 seconds. */
    String closed() throws Exception {
        return closed.get(20, TimeUnit.SECONDS);
    }

    boolean hasMessages() {
        return !messages.isEmpty();
    }

    String protocol() {
        return socket.getSubprotocol();
    }

    void send(String text) {
        socket.sendText(text, true).join();
    }

    /** Says goodbye, as a client that has seen enough. */
    void close() {
        socket.sendClose(WebSocket.NORMAL_CLOSURE, "").join();
    }
}
