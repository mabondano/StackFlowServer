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
package com.merlab.stackflow.application.rag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.error.EngineNotInstalledException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.rag.RagAudit;
import com.merlab.stackflow.domain.rag.RagDocument;
import com.merlab.stackflow.domain.rag.RagIndexing;
import com.merlab.stackflow.domain.rag.RagIssue;
import com.merlab.stackflow.domain.rag.RagOutcome;
import com.merlab.stackflow.domain.rag.RagQuery;
import com.merlab.stackflow.domain.rag.RagResult;
import com.merlab.stackflow.domain.rag.RagSource;
import com.merlab.stackflow.domain.rag.RagTrace;
import com.merlab.stackflow.jobs.JobHandler;
import com.merlab.stackflow.ports.PegasusRagPort;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** The three {@code RAG_…} handlers with a simulated PegasusRAG (J1.4). */
class PegasusJobHandlersTest {

    private static final Map<String, Object> QUESTION =
            Map.of("useCaseId", "doc-summary", "sessionId", "s1", "userInput", "What is it about?");

    private final PegasusRagPort pegasus = mock(PegasusRagPort.class);
    private final PegasusRagService service = mock(PegasusRagService.class);
    private final JobContext context = mock(JobContext.class);
    private final JobHandler query = new PegasusQueryJobHandler(pegasus, service);
    private final JobHandler scenario = new PegasusScenarioJobHandler(pegasus, service);
    private final JobHandler indexing = new PegasusIndexingJobHandler(pegasus, service);

    @Test
    void givesTheAnswerWithTheFieldsOfTheDto() throws Exception {
        when(pegasus.query(new RagQuery("doc-summary", "s1", "What is it about?", null), context)).thenReturn(
                new RagResult(RagOutcome.COMPLETED, true, "doc-summary", "About tempo.", "TEXT",
                        List.of(new RagSource(RagSource.SOURCE, "S1", 0.5, null)),
                        List.of(new RagIssue("LOW_RECALL", "only one source", RagIssue.WARNING)),
                        new RagTrace("t1", "doc-summary", null, List.of(new RagTrace.Event("retrieve", "OK", 3))),
                        new RagAudit("PASSED", null, null)));
        query.validate(QUESTION);
        verify(service).checkUseCase("doc-summary");
        assertEquals(Map.of("success", true, "valid", true, "useCaseId", "doc-summary", "outputFormat", "TEXT",
                "finalOutput", "About tempo.",
                "artifacts", List.of(Map.of("type", "SOURCE", "id", "S1", "score", 0.5)),
                "errors", List.of(Map.of("code", "LOW_RECALL", "message", "only one source", "severity", "WARNING")),
                "trace", Map.of("traceId", "t1", "flowName", "doc-summary",
                        "events", List.of(Map.of("operator", "retrieve", "type", "OK", "durationMs", 3L))),
                "auditResponse", Map.of("validation", "PASSED", "quality", Map.of())),
                query.execute(QUESTION, context).value());
        ArgumentCaptor<JobEvent> events = ArgumentCaptor.forClass(JobEvent.class);
        verify(context, times(3)).emit(events.capture());
        assertEquals(List.of("STARTED", "OK", "COMPLETED"),
                events.getAllValues().stream().map(JobEvent::status).toList());
    }

    @Test
    void aStoppedRunIsAResultToo() throws Exception {
        when(pegasus.runScenario("guardrail-smoke", context)).thenReturn(
                new RagResult(RagOutcome.ABORTED, false, "guardrail-smoke", null, null, null, null, null, null));
        assertEquals(Map.of("success", false, "valid", false, "useCaseId", "guardrail-smoke", "artifacts", List.of(),
                "errors", List.of()), scenario.execute(Map.of("name", "guardrail-smoke"), context).value());
    }

    @Test
    void indexesStoredFiles() throws Exception {
        Map<String, Object> payload = Map.of("collection", "notes", "fileIds", List.of("7", 8), "rebuild", true);
        RagIndexing expected = new RagIndexing("notes", List.of("7", "8"), true, null);
        List<RagDocument> documents = List.of(new RagDocument("a.txt", 3, InputStream::nullInputStream));
        when(service.checkIndexing(expected)).thenReturn(documents);
        when(pegasus.index(expected, documents, context)).thenReturn(Map.of("chunks", 12));
        indexing.validate(payload);
        verify(service).checkIndexing(expected);
        indexing.validate(Map.of("collection", "my-notes", "fileIds", List.of("7"),
                "options", Map.of("title", "My notes", "target", "HYBRID", "exampleQuestion", "Why?")));
        assertEquals(Map.of("chunks", 12), indexing.execute(payload, context).value());
    }

    @Test
    void wrongInputIsRefused() {
        for (Map<String, Object> wrong : List.<Map<String, Object>>of(Map.of(),
                Map.of("useCaseId", "x", "sessionId", "s1", "userInput", " "),
                Map.of("useCaseId", "x", "sessionId", "s1", "userInput", "Hi", "orchestrationMode", 3),
                Map.of("useCaseId", "x", "sessionId", "s1", "userInput", "Hi", "coffee", true))) {
            assertThrows(ValidationFailedException.class, () -> query.validate(wrong), wrong.toString());
        }
        assertThrows(ValidationFailedException.class, () -> scenario.validate(Map.of("name", "")));
        for (Map<String, Object> wrong : List.<Map<String, Object>>of(Map.of("collection", "notes"),
                Map.of("collection", "notes", "fileIds", List.of()),
                Map.of("collection", "My_Notes", "fileIds", List.of("7")),
                Map.of("collection", "notes", "fileIds", List.of("7"), "options", Map.of("target", "ORACLE")),
                Map.of("collection", "notes", "fileIds", List.of("7"), "options", Map.of("chunkSize", 800)),
                Map.of("collection", "notes", "fileIds", List.of("7"), "rebuild", "yes"))) {
            assertThrows(ValidationFailedException.class, () -> indexing.validate(wrong), wrong.toString());
        }
    }

    /** Without PegasusRAG that is the answer, also to a wrong request. */
    @Test
    void withoutPegasusThereIsNoJob() {
        doThrow(new EngineNotInstalledException("pegasus")).when(service).requireInstalled();
        for (JobHandler handler : List.of(query, scenario, indexing)) {
            assertThrows(EngineNotInstalledException.class, () -> handler.validate(Map.of()));
        }
        when(pegasus.query(any(), eq(context))).thenThrow(new EngineNotInstalledException("pegasus"));
        assertThrows(EngineNotInstalledException.class, () -> query.execute(QUESTION, context));
    }
}
