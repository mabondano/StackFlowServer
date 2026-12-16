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
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.merlab.stackflow.domain.rag.RagIssue;
import com.merlab.stackflow.domain.rag.RagOutcome;
import com.merlab.stackflow.domain.rag.RagResult;
import com.merlab.stackflow.domain.rag.RagSource;
import com.merlab.stackflow.domain.rag.RagTrace;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@link PegasusAnswers}: the texts are those of the MiniServer. */
class PegasusAnswersTest {

    private static final String END = "\n\nQUERY UNDERSTANDING:\n- Language: ENGLISH\n\nRun log: C:\\logs\\a.md\n";

    private static RagResult read(String output, String status, boolean valid) {
        ObjectNode answer = new ObjectMapper().createObjectNode().put("output", output);
        answer.putObject("telemetry").put("runId", "r1").put("status", status).put("valid", valid);
        return PegasusAnswers.read("doc-summary", "Why?\nAnd how?", answer);
    }

    @Test
    void readsAnAnswer() {
        RagResult result = read("""
                MiniRAG OK
                UseCase: doc-summary
                Question: Why?
                And how?
                Valid: false

                OUTPUT:
                Because.

                - Source: manual.pdf
                - Source: manual.pdf

                Execution time: 1.234 seconds

                AUDIT TRACE:
                - retrieval (Bm25, outcome=COMPLETED, duration=12 ms)
                - judge (status=FAILED, durationMs=7, decision=none)
                - no step""" + END, "OK", false);
        assertEquals(RagOutcome.COMPLETED, result.outcome());
        assertFalse(result.valid());
        assertEquals("Because.\n\n- Source: manual.pdf\n- Source: manual.pdf", result.output());
        assertEquals(List.of(new RagSource("SOURCE", "manual.pdf", 0, null)), result.sources());
        assertEquals("NOT_VALID", result.issues().get(0).code());
        assertEquals(new RagTrace("r1", "doc-summary", null, List.of(new RagTrace.Event("retrieval", "COMPLETED", 12),
                new RagTrace.Event("judge", "FAILED", 7))), result.trace());
        assertEquals("FAILED", result.audit().validation());
    }

    @Test
    void readsAnError() {
        RagResult result = read("ERROR:\nUseCase: doc-summary\nQuestion: Why?\nAnd how?\nNo such table" + END, "ERROR",
                false);
        assertEquals(RagOutcome.ABORTED, result.outcome());
        assertEquals(List.of(new RagIssue("PEGASUS_ERROR", "No such table", RagIssue.ERROR)), result.issues());
        assertEquals("PegasusRAG gives no reason",
                read("ERROR:\nUseCase: x\nQuestion: Why?\nAnd how?\nnull" + END, "ERROR", false).issues().get(0).message());
    }

    @Test
    void knowsThatTheModelWasTooSlow() {
        assertTrue(PegasusAnswers.modelDidNotAnswer(read("MiniRAG FAILED\nUseCase: x\nQuestion: Why?\n\nOUTPUT:\n"
                + "LLM_GENERATION_FAILED: Could not call Ollama API\n\nExecution time: 60.0 seconds", "FAILED", false)));
        assertFalse(PegasusAnswers.modelDidNotAnswer(read("ERROR:\nNo such table" + END, "ERROR", false)));
    }

    @Test
    void aBareTextIsAnAnswerToo() {
        RagResult result = read("{\"chords\":[\"Am\",\"F\"]}" + END, "COMMAND", false);
        assertTrue(result.valid());
        assertEquals("{\"chords\":[\"Am\",\"F\"]}", result.output());
        assertEquals("JSON", result.outputFormat());
        assertEquals(List.of(), result.trace().events());
        assertEquals("TEXT", read("[not JSON", "COMMAND", false).outputFormat());
    }
}
