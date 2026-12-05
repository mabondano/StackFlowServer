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
package com.merlab.stackflow.contract.rag;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link RunLogDTO}, {@link RunLogEntryDTO}, {@link RunLogListDTO} and {@link RunLogAnalysisDTO}. */
class RunLogDTOTest {

    private static final String ID = "2026-12-05_120000_document-summary";

    private static RunLogDTO full() {
        return new RunLogDTO(ID, "full-rag", "document-summary", "COMPLETED", "2026-12-05T12:00:00Z", 1_240,
                List.of(new RunLogEntryDTO(1, "2026-12-05T12:00:00.010Z", "INFO", "retrieve", "4 sources")));
    }

    @Test
    void logReadsTheDocumentedJson() {
        String json = "{\"id\":\"" + ID + "\",\"flowName\":\"full-rag\",\"useCaseId\":\"document-summary\","
                + "\"status\":\"COMPLETED\",\"startedAt\":\"2026-12-05T12:00:00Z\",\"durationMs\":1240,\"entries\":[{"
                + "\"seq\":1,\"timestamp\":\"2026-12-05T12:00:00.010Z\",\"level\":\"INFO\",\"operator\":\"retrieve\","
                + "\"message\":\"4 sources\"}]}";
        assertEquals(full(), fromJson(json, RunLogDTO.class));
        assertEquals(json, toJson(full()));
        assertValid(full());
    }

    @Test
    void listHoldsLogsWithoutEntries() {
        RunLogListDTO list = new RunLogListDTO(List.of(full().withoutEntries()));
        assertNull(list.items().get(0).entries());
        assertEquals("{\"items\":[{\"id\":\"" + ID + "\",\"flowName\":\"full-rag\",\"useCaseId\":\"document-summary\","
                + "\"status\":\"COMPLETED\",\"startedAt\":\"2026-12-05T12:00:00Z\",\"durationMs\":1240}]}", toJson(list));
        assertEquals(list, roundTrip(list, RunLogListDTO.class));
        assertValid(list);
        assertValid(new RunLogListDTO(List.of()));
        assertTrue(RunLogListDTO.DEFAULT_LIMIT <= RunLogListDTO.MAX_LIMIT);
    }

    @Test
    void idIsANameNeverAPath() {
        for (String id : new String[] {"../secret", "logs/run.md", "C:\\logs\\run.md", "", "x".repeat(201)}) {
            assertEquals(Set.of("id"), violatedFields(new RunLogDTO(id, null, null, "COMPLETED", null, 0, null)), id);
        }
        assertValid(new RunLogDTO("run-1.md", null, null, "FAILED", null, 0, List.of()));
    }

    @Test
    void entriesAreValidatedInCascade() {
        assertEquals(Set.of("status", "durationMs", "entries[0].seq", "entries[0].level", "entries[0].message"),
                violatedFields(new RunLogDTO("r", null, null, " ", null, -1,
                        List.of(new RunLogEntryDTO(0, null, "", null, null)))));
        assertValid(new RunLogEntryDTO(2, null, "WARN", null, ""));
    }

    @Test
    void analysisReadsTheDocumentedJson() {
        RunLogAnalysisDTO analysis = new RunLogAnalysisDTO(ID, "r-81", "2026-12-05T12:00:00Z", "document-summary", "s1",
                null, "COMPLETED", true, 1_240, "llama3.1:8b", "ALLOWED", List.of("rom-9-3"), List.of());
        String json = "{\"id\":\"" + ID + "\",\"runId\":\"r-81\",\"timestamp\":\"2026-12-05T12:00:00Z\","
                + "\"useCaseId\":\"document-summary\",\"sessionId\":\"s1\",\"status\":\"COMPLETED\",\"valid\":true,"
                + "\"durationMs\":1240,\"model\":\"llama3.1:8b\",\"guardrailStatus\":\"ALLOWED\","
                + "\"sources\":[\"rom-9-3\"],\"errors\":[]}";
        assertEquals(analysis, fromJson(json, RunLogAnalysisDTO.class));
        assertEquals(json, toJson(analysis));
        assertValid(analysis);
        assertFalse(analysis.hasErrors());
    }

    @Test
    void failedAnalysisAndChecks() {
        RunLogAnalysisDTO failed = new RunLogAnalysisDTO(ID, null, null, null, null, "query", "FAILED", false, 30_000,
                null, null, List.of(), List.of("LLM timeout"));
        assertEquals(failed, roundTrip(failed, RunLogAnalysisDTO.class));
        assertValid(failed);
        assertTrue(failed.hasErrors());
        assertEquals(Set.of("id", "status", "durationMs", "sources", "errors"), violatedFields(new RunLogAnalysisDTO(
                "", null, null, null, null, null, "", false, -1, null, null, null, null)));
    }
}
