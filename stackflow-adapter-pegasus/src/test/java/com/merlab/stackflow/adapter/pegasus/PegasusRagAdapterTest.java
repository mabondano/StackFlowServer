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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.error.CapabilityNotSupportedException;
import com.merlab.stackflow.domain.error.EngineNotInstalledException;
import com.merlab.stackflow.domain.error.EngineUnavailableException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.domain.rag.Conversation;
import com.merlab.stackflow.domain.rag.RagOutcome;
import com.merlab.stackflow.domain.rag.RagQuery;
import com.merlab.stackflow.domain.rag.RagResult;
import com.merlab.stackflow.domain.rag.RagUseCase;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The real PegasusRAG, without its models: {@code .invalid} is no computer. Its flow simple-qa needs none. */
class PegasusRagAdapterTest {

    @TempDir
    static Path folder;

    private final PegasusRagAdapter pegasus =
            new PegasusRagAdapter(() -> Optional.of("mac-mini.invalid"), () -> folder);

    @AfterEach
    void stop() {
        pegasus.close();
    }

    private RagResult ask(String useCase, String question) {
        return pegasus.query(new RagQuery(useCase, "test", question, null), null);
    }

    @Test
    void listsWhatTheLibraryHas() throws Exception {
        List<String> ids = pegasus.useCases().stream().map(RagUseCase::id).toList();
        assertTrue(ids.size() > 60, ids.toString());
        assertTrue(ids.containsAll(List.of("simple-qa", "doc-summary", "bible-qa", "midi-progression")), ids.toString());
        assertEquals("What is MerLabRAG?", pegasus.useCases().stream().filter(one -> one.id().equals("simple-qa"))
                .findFirst().orElseThrow().exampleQuestion());
        assertEquals(List.of("simple-qa", "simple-qa-live", "technical-validation-fail"),
                pegasus.flows().stream().sorted().toList());
        String profile = Files.readString(folder.resolve("config/runtimes/local-ollama.yaml"));
        assertTrue(profile.contains("baseUri: http://mac-mini.invalid:11434"), profile);
        assertFalse(profile.contains("localhost"), profile);
    }

    @Test
    void answersAndWritesItsLog() {
        RagResult answer = ask("simple-qa", "What is MerLabRAG?");
        assertEquals(RagOutcome.COMPLETED, answer.outcome());
        assertTrue(answer.valid());
        assertFalse(answer.output().isBlank());
        assertFalse(answer.output().contains("AUDIT TRACE"), answer.output());
        assertEquals("TEXT", answer.outputFormat());
        assertEquals(5, answer.trace().events().size(), answer.trace().toString());

        String log = pegasus.runLogs(1).get(0).id();
        assertEquals("simple-qa", pegasus.runLog(log).useCaseId());
        assertEquals(5, pegasus.runLog(log).entries().size());
        assertTrue(pegasus.runLogText(log).contains("What is MerLabRAG?"));
        assertEquals(answer.trace().traceId(), pegasus.analyzeRunLog(log).runId());
        assertThrows(NotFoundException.class, () -> pegasus.runLog("coffee.md"));
        assertThrows(NotFoundException.class, () -> pegasus.runLogText("../pom.xml"));
    }

    /** "stop" is a question here, and no command to the engine. */
    @Test
    void aQuestionIsNeverACommand() {
        for (String word : List.of("stop", "Reload", "tool list")) {
            RagResult answer = ask("simple-qa", word);
            assertEquals(5, answer.trace().events().size(), answer.toString());
        }
    }

    @Test
    void saysWhatItCannotDo() {
        assertEquals("simple-qa", pegasus.runScenario("simple-qa", null).useCaseId());
        assertTrue(pegasus.runScenario("simple-qa", null).valid());
        assertThrows(ValidationFailedException.class, () -> pegasus.runScenario("coffee", null));
        assertThrows(CapabilityNotSupportedException.class,
                () -> pegasus.query(new RagQuery("simple-qa", "test", "Hi", "FULL_RAG"), null));
        assertThrows(CapabilityNotSupportedException.class, () -> pegasus.index(null, List.of(), null));
        assertThrows(CapabilityNotSupportedException.class, pegasus::conversations);
        assertEquals(Conversation.State.MEMORY_NOT_CONFIGURED, pegasus.conversation("test").state());
        assertEquals(0, pegasus.messages("test", 5).total());
    }

    @Test
    void withoutItsModelsItIsDegraded() {
        assertEquals(HealthState.DEGRADED, pegasus.health().state());
        assertThrows(EngineUnavailableException.class, () -> ask("simple-qa-live", "Hi"));
        assertEquals(HealthState.DEGRADED, pegasus.reload().state());
        assertNotNull(ask("simple-qa", "After the reload").output());
    }

    @Test
    void withoutAnAddressItIsNotInstalled() {
        try (PegasusRagAdapter none = new PegasusRagAdapter(Optional::empty, () -> folder)) {
            assertFalse(none.installed());
            assertEquals(HealthState.NOT_INSTALLED, none.health().state());
            assertThrows(EngineNotInstalledException.class, none::useCases);
            assertThrows(EngineNotInstalledException.class, none::conversations);
            assertThrows(EngineNotInstalledException.class, () -> none.messages("test", 5));
        }
        try (PegasusRagAdapter wrong = new PegasusRagAdapter(() -> Optional.of("http://mac"), () -> folder)) {
            assertEquals(HealthState.DOWN, wrong.health().state());
            assertThrows(EngineUnavailableException.class, wrong::flows);
        }
    }
}
