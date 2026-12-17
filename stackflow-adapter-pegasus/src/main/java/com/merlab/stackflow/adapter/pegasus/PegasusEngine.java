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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.EngineUnavailableException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnprocessableResultException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.ports.PegasusRagPort;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import pegasus.devapp.DevAppRuntimeFactory;
import pegasus.devapp.miniserver.MiniServerRunner;
import pegasus.runtime.resource.ResourceLoaderConfig;

/**
 * One running PegasusRAG (J2.4): its MiniServer at a free port of {@code localhost}, and the calls to it.
 *
 * <p>The MiniServer works on one question at a time; so does this class, also when somebody cancels a job while the
 * model is still busy with its question. Lists and logs do not wait for a question.</p>
 */
final class PegasusEngine implements AutoCloseable {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final int PORT_ATTEMPTS = 5;
    private static final long CHECK_MILLIS = 250;
    /** The longest a question that still runs may go on after a reload. */
    private static final int LAST_ANSWER_SECONDS = 600;

    private final HttpServer server;
    private final ExecutorService threads;
    private final PegasusTools tools;
    private final URI address;
    private final Semaphore questions = new Semaphore(1, true);
    private final HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();

    PegasusEngine(HttpServer server, ExecutorService threads, PegasusTools tools) {
        this.tools = tools;
        this.server = server;
        this.threads = threads;
        this.address = URI.create("http://" + MiniServerRunner.HOST + ":" + server.getAddress().getPort());
    }

    /** Starts the library with its own configuration of this folder. */
    static PegasusEngine start(PegasusServerConfig config) {
        Thread current = Thread.currentThread();
        ClassLoader before = current.getContextClassLoader();
        ClassLoader library = MiniServerRunner.class.getClassLoader();
        current.setContextClassLoader(library);
        ExecutorService threads = threads(library);
        try {
            System.setProperty(ResourceLoaderConfig.RESOURCE_ROOT_PROPERTY, config.folder().toString());
            HttpServer server = server();
            server.setExecutor(threads);
            server.start();
            return new PegasusEngine(server, threads, PegasusTools.start());
        } catch (RuntimeException | IOException e) {
            threads.shutdownNow();
            throw new EngineUnavailableException(PegasusRagPort.ENGINE, "PegasusRAG cannot start", e);
        } finally {
            current.setContextClassLoader(before);
        }
    }

    /** The library wants to know its port before; another program could take it in between. */
    private static HttpServer server() throws IOException {
        var runtime = DevAppRuntimeFactory.createOllamaRuntime();
        for (int attempt = 1;; attempt++) {
            int port;
            try (ServerSocket free = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
                port = free.getLocalPort();
            }
            try {
                return new MiniServerRunner(port, runtime).createServer();
            } catch (java.net.BindException e) {
                if (attempt == PORT_ATTEMPTS) {
                    throw e;
                }
            }
        }
    }

    private static ExecutorService threads(ClassLoader library) {
        AtomicInteger number = new AtomicInteger();
        return Executors.newCachedThreadPool(work -> {
            Thread thread = new Thread(work, "pegasus-" + number.incrementAndGet());
            thread.setDaemon(true);
            thread.setContextClassLoader(library);
            return thread;
        });
    }

    PegasusTools tools() {
        return tools;
    }

    JsonNode get(String path) {
        return body(wait(send(HttpRequest.newBuilder(address.resolve(path)).build()), null));
    }

    /** Something that does not wait for a question. */
    JsonNode post(String path, Map<String, String> fields) {
        return body(wait(send(post(path, JSON.valueToTree(fields).toString())), null));
    }

    /** A question; it waits until the ones before it are done. */
    JsonNode ask(String path, Map<String, String> fields, JobContext context) {
        return ask(path, fields, context, null);
    }

    /** @param first sees the answer before the next question starts, which may write the same files again */
    JsonNode ask(String path, Map<String, String> fields, JobContext context, Consumer<String> first) {
        return ask(post(path, JSON.valueToTree(fields).toString()), context, context, first);
    }

    /**
     * Something of UseCase Factory; it waits like a question.
     *
     * @param waiting cancels it before it starts
     * @param running cancels it later too; {@code null} to wait for its end
     */
    JsonNode factory(String path, String type, HttpRequest.BodyPublisher body, JobContext waiting, JobContext running) {
        return ask(HttpRequest.newBuilder(address.resolve(path)).header("Content-Type", type).POST(body).build(),
                waiting, running, null);
    }

    /** Something of UseCase Factory that needs no model, so it does not wait for a question. */
    JsonNode factory(String path, String type, HttpRequest.BodyPublisher body) {
        return body(wait(send(HttpRequest.newBuilder(address.resolve(path)).header("Content-Type", type).POST(body)
                .build()), null));
    }

    private JsonNode ask(HttpRequest request, JobContext waiting, JobContext running, Consumer<String> first) {
        try {
            while (!questions.tryAcquire(CHECK_MILLIS, TimeUnit.MILLISECONDS)) {
                stopIfCancelled(waiting);
            }
        } catch (InterruptedException e) {
            throw interrupted();
        }
        CompletableFuture<HttpResponse<String>> answer = first == null
                ? send(request) : send(request).thenApply(response -> {
            first.accept(response.body());
            return response;
        });
        answer.whenComplete((response, error) -> questions.release());
        return body(wait(answer, running));
    }

    private HttpRequest post(String path, String json) {
        return HttpRequest.newBuilder(address.resolve(path)).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json)).build();
    }

    private CompletableFuture<HttpResponse<String>> send(HttpRequest request) {
        return http.sendAsync(request, HttpResponse.BodyHandlers.ofString());
    }

    private static HttpResponse<String> wait(CompletableFuture<HttpResponse<String>> answer, JobContext context) {
        while (true) {
            try {
                return answer.get(CHECK_MILLIS, TimeUnit.MILLISECONDS);
            } catch (TimeoutException e) {
                stopIfCancelled(context);
            } catch (InterruptedException e) {
                throw interrupted();
            } catch (ExecutionException e) {
                // The MiniServer closes the connection if the library throws something it does not expect
                throw new EngineUnavailableException(PegasusRagPort.ENGINE, "PegasusRAG broke off its answer", e);
            }
        }
    }

    private static void stopIfCancelled(JobContext context) {
        if (context != null && context.isCancellationRequested()) {
            throw new CancellationException("The job is cancelled");
        }
    }

    private static CancellationException interrupted() {
        Thread.currentThread().interrupt();
        return new CancellationException("The call to PegasusRAG was interrupted");
    }

    private static JsonNode body(HttpResponse<String> answer) {
        JsonNode body;
        try {
            body = JSON.readTree(answer.body());
        } catch (JsonProcessingException e) {
            throw new EngineUnavailableException(PegasusRagPort.ENGINE, "PegasusRAG did not send JSON", e);
        }
        if (answer.statusCode() == 400) {
            throw new ValidationFailedException(body.path("error").asText("PegasusRAG refuses the request"), List.of());
        }
        if (answer.statusCode() == 409) {
            throw new ConflictException(body.path("error").asText("PegasusRAG refuses the request"));
        }
        if (answer.statusCode() == 404) {
            throw new NotFoundException(body.path("error").asText("PegasusRAG does not have it"));
        }
        if (answer.statusCode() == 422) {
            throw new UnprocessableResultException(body.path("error").asText("PegasusRAG cannot do it"), null);
        }
        if (answer.statusCode() != 200) {
            throw new EngineUnavailableException(PegasusRagPort.ENGINE,
                    "PegasusRAG answered with HTTP " + answer.statusCode() + ": " + body.path("error").asText("-"));
        }
        return body;
    }

    /** Takes no new calls; a question that still runs gets its answer. */
    @Override
    public void close() {
        Thread end = new Thread(() -> {
            try {
                questions.tryAcquire(LAST_ANSWER_SECONDS, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            stop();
        }, "pegasus-stop");
        end.setDaemon(true);
        end.start();
    }

    /** Stops at once. */
    void stop() {
        server.stop(0);
        threads.shutdownNow();
    }
}
