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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.merlab.stackflow.domain.error.CapabilityNotSupportedException;
import com.merlab.stackflow.domain.error.EngineNotInstalledException;
import com.merlab.stackflow.domain.error.EngineUnavailableException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UpstreamTimeoutException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.rag.Conversation;
import com.merlab.stackflow.domain.rag.RagDocument;
import com.merlab.stackflow.domain.rag.RagIndexing;
import com.merlab.stackflow.domain.rag.RagOutcome;
import com.merlab.stackflow.domain.rag.RagQuery;
import com.merlab.stackflow.domain.rag.RagResult;
import com.merlab.stackflow.domain.rag.RagTool;
import com.merlab.stackflow.domain.rag.RagUseCase;
import com.merlab.stackflow.domain.rag.RunLog;
import com.merlab.stackflow.ports.PegasusRagPort;
import com.merlab.stackflow.ports.UseCaseFactoryPort;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import pegasus.devapp.miniserver.MiniServerRunner;

/**
 * {@link PegasusRagPort} with the real PegasusRAG (J2.5). It starts with the first call that needs it. Without the
 * address of the computer with the models it counts as not installed.
 */
public class PegasusRagAdapter implements PegasusRagPort, AutoCloseable {

    /** {@code /health/ready} is called often; a Mac mini that is off must not slow down every call. */
    static final Duration HEALTH_AGE = Duration.ofSeconds(30);

    private static final Duration OLLAMA_TIMEOUT = Duration.ofSeconds(3);
    /** Texts the MiniServer takes for a command to itself. */
    private static final Set<String> COMMANDS = Set.of("status", "use-cases", "usecases", "help", "version", "release-info",
            "reload", "stop", "minitools");
    /** Starts a question, and is not part of it. */
    private static final String ASK = "ask ";

    /** Use cases that read an image or a sound: their question is the name of a file. */
    private static final Set<String> READS_A_FILE = Set.of("m58a-ext-image-note-recognition",
            "m58a-ext-audio-note-recognition", "m58a-ext-audio-model-note-recognition");

    private record Check(boolean reachable, Instant at) {
    }

    private record Running(PegasusServerConfig config, PegasusEngine engine) {
    }

    private final Supplier<Optional<String>> host;
    private final Supplier<Path> folder;
    private final HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(OLLAMA_TIMEOUT).build();

    private final PegasusFiles files = new PegasusFiles(Path.of("target"));
    private final PegasusFactory factory = new PegasusFactory(this::engine);

    private volatile Running running;
    private volatile Check last;

    /**
     * @param host   computer with the models and the databases, read at each start
     * @param folder folder with the configuration of PegasusRAG
     */
    public PegasusRagAdapter(Supplier<Optional<String>> host, Supplier<Path> folder) {
        this.host = host;
        this.folder = folder;
    }

    /** Its UseCase Factory; it starts the engine at the first call. */
    UseCaseFactoryPort factory() {
        return factory;
    }

    private Running running() {
        Running known = running;
        if (known != null) {
            return known;
        }
        synchronized (this) {
            if (running == null) {
                running = start();
            }
            return running;
        }
    }

    private PegasusEngine engine() {
        return running().engine();
    }

    private String address() {
        return host.get().orElseThrow(() -> new EngineNotInstalledException(ENGINE)).strip();
    }

    private Running start() {
        String address = address();
        PegasusServerConfig config =
                PegasusServerConfig.write(folder.get(), address, MiniServerRunner.class.getClassLoader());
        return new Running(config, PegasusEngine.start(config));
    }

    @Override
    public boolean installed() {
        return host.get().isPresent();
    }

    /** Without its models it still has its lists and logs, so it is only {@code DEGRADED}. */
    @Override
    public EngineHealth health() {
        if (!installed()) {
            return EngineHealth.of(ENGINE, HealthState.NOT_INSTALLED);
        }
        Check known = last;
        if (known == null || known.at().isBefore(Instant.now().minus(HEALTH_AGE))) {
            try {
                known = check();
            } catch (EngineUnavailableException e) {
                return EngineHealth.of(ENGINE, HealthState.DOWN);
            }
        }
        return EngineHealth.of(ENGINE, known.reachable() ? HealthState.UP : HealthState.DEGRADED);
    }

    private Check check() {
        URI ollama = running().config().ollama();
        boolean reachable = false;
        try {
            reachable = http.send(HttpRequest.newBuilder(ollama.resolve("/api/version")).timeout(OLLAMA_TIMEOUT).build(),
                    HttpResponse.BodyHandlers.discarding()).statusCode() == 200;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException e) {
            // Off, or not in this network: not reachable
        }
        Check check = new Check(reachable, Instant.now());
        last = check;
        return check;
    }

    /** The new one starts first: if it cannot, the old one goes on. */
    @Override
    public synchronized EngineHealth reload() {
        Running before = running;
        running = start();
        last = null;
        if (before != null) {
            before.engine().close();
        }
        return health();
    }

    @Override
    public List<RagUseCase> useCases() {
        List<RagUseCase> useCases = new ArrayList<>();
        for (JsonNode useCase : engine().get(MiniServerRunner.USE_CASES_ENDPOINT).path("useCases")) {
            String family = PegasusAnswers.text(useCase, "family");
            useCases.add(new RagUseCase(useCase.path("id").asText(), useCase.path("title").asText(),
                    PegasusAnswers.text(useCase, "description"), PegasusAnswers.text(useCase, "type"),
                    PegasusAnswers.text(useCase, "flow"), family == null ? List.of() : List.of(family),
                    PegasusAnswers.text(useCase, "exampleQuestion")));
        }
        return useCases;
    }

    @Override
    public List<String> flows() {
        return PegasusAnswers.texts(engine().get(MiniServerRunner.FLOWS_ENDPOINT));
    }

    @Override
    public RagResult query(RagQuery query, JobContext context) {
        if (query.mode() != null) {
            throw new CapabilityNotSupportedException("In PegasusRAG the use case decides its mode; leave it out");
        }
        String question = query.input().strip();
        String command = question.toLowerCase(Locale.ROOT);
        String send = COMMANDS.contains(command) || command.startsWith("tool ") ? ASK + question : question;
        Path folder = null;
        Path input = null;
        if (READS_A_FILE.contains(query.useCaseId())) {
            if (query.file() != null) {
                folder = this.folder.get().toAbsolutePath().normalize().resolve("input")
                        .resolve(UUID.randomUUID().toString());
                input = PegasusFiles.write(folder, query.file());
                send = input.toString();
            } else if (question.contains("..") || question.matches("([A-Za-z]:|[/\\\\]).*")) {
                throw new ValidationFailedException("A use case for images or sounds takes file:<id> of a file in /files");
            }
        }
        List<RagDocument> made = new ArrayList<>();
        JsonNode answer;
        try {
            answer = engine().ask(MiniServerRunner.COMMAND_ENDPOINT, Map.of("command", send, "sessionId", query.sessionId(),
                    "useCaseId", query.useCaseId()), context, text -> made.addAll(files.named(PegasusAnswers.textOf(text))));
        } finally {
            if (input != null) {
                PegasusFiles.delete(folder, input);
            }
        }
        if (answer instanceof ObjectNode all) {
            all.put("output", files.hide(all.path("output").asText(), folder));
        }
        RagResult result = PegasusAnswers.read(query.useCaseId(), question, answer);
        result = result.with(result.sources(), made);
        if (result.outcome() != RagOutcome.COMPLETED) {
            failIfTheModelsAreAway(result);
        }
        return result;
    }

    /** PegasusRAG tells it in its own words; a client needs to know that it can try again later. */
    private void failIfTheModelsAreAway(RagResult result) {
        if (!check().reachable()) {
            throw new EngineUnavailableException(ENGINE, "PegasusRAG cannot reach Ollama");
        }
        if (PegasusAnswers.modelDidNotAnswer(result)) {
            throw new UpstreamTimeoutException(ENGINE, "The model of PegasusRAG did not answer in time", null);
        }
    }

    @Override
    public RagResult runScenario(String name, JobContext context) {
        JsonNode answer = engine().ask(MiniServerRunner.SCENARIO_ENDPOINT, Map.of("name", name), context);
        boolean completed = "COMPLETED".equals(answer.path("status").asText());
        return new RagResult(completed ? RagOutcome.COMPLETED : RagOutcome.ABORTED,
                "PASSED".equals(answer.path("result").asText()), name, answer.path("result").asText(), "TEXT", null, null,
                null, null);
    }

    @Override
    public Map<String, Object> index(RagIndexing indexing, List<RagDocument> documents, JobContext context) {
        return factory.publish(indexing, documents, context);
    }

    @Override
    public List<RagTool> tools() {
        return engine().tools().list();
    }

    @Override
    public RagTool.Result runTool(String id, Map<String, String> parameters, byte[] content) {
        return engine().tools().run(id, parameters, content);
    }

    @Override
    public List<Conversation> conversations() {
        throw noMemory();
    }

    @Override
    public Conversation conversation(String sessionId) {
        address();
        return Conversation.none(sessionId, Conversation.State.MEMORY_NOT_CONFIGURED);
    }

    @Override
    public Conversation.Messages messages(String sessionId, int limit) {
        address();
        return new Conversation.Messages(0, List.of());
    }

    @Override
    public Conversation clearConversation(String sessionId) {
        throw noMemory();
    }

    private CapabilityNotSupportedException noMemory() {
        address();
        return new CapabilityNotSupportedException("PegasusRAG keeps no conversations");
    }

    /** The library gives its 50 newest logs. */
    @Override
    public List<RunLog> runLogs(int limit) {
        List<RunLog> logs = new ArrayList<>();
        for (JsonNode log : engine().get(MiniServerRunner.RUN_LOGS_ENDPOINT).path("logs")) {
            if (logs.size() < limit) {
                logs.add(PegasusAnswers.runLog(log, List.of()));
            }
        }
        return logs;
    }

    @Override
    public RunLog runLog(String id) {
        return PegasusAnswers.runLog(summary(id), PegasusAnswers.entries(runLogText(id)));
    }

    @Override
    public String runLogText(String id) {
        return found(id, engine().get(MiniServerRunner.RUN_LOGS_RAW_ENDPOINT + "?file="
                + URLEncoder.encode(id, StandardCharsets.UTF_8))).path("content").asText();
    }

    @Override
    public RunLog.Analysis analyzeRunLog(String id) {
        return PegasusAnswers.analysis(summary(id));
    }

    private JsonNode summary(String id) {
        return found(id, engine().post(MiniServerRunner.RUN_LOGS_ANALYZE_ENDPOINT, Map.of("file", id))).path("summary");
    }

    private static JsonNode found(String id, JsonNode answer) {
        if (answer.has("error")) {
            throw new NotFoundException("Run log not found: " + id);
        }
        return answer;
    }

    @Override
    public synchronized void close() {
        if (running != null) {
            running.engine().stop();
            running = null;
        }
    }
}
