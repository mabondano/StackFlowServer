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
import static com.merlab.stackflow.contract.support.JsonTestSupport.mapper;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.contract.job.JobResultDTO;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link RagResponseDTO} and its parts. */
class RagResponseDTOTest {

    private static final RagArtifactDTO SOURCE = new RagArtifactDTO("SOURCE", "rom-9-3", 0.82, "text of the passage");

    private static RagResponseDTO answer() {
        return new RagResponseDTO(true, true, "document-summary", "TEXT", "Chapter 9 says ...", List.of(SOURCE),
                List.of(), new RagTraceDTO("t-5c1e", "full-rag", "FULL_RAG", List.of(
                        new RagTraceEventDTO("retrieve", "COMPLETED", 38),
                        new RagTraceEventDTO("generate", "COMPLETED", 1_200))),
                new RagAuditDTO("PASSED", "ALLOWED", Map.of("groundedness", 0.91)));
    }

    @Test
    void readsTheReferenceShape() {
        String json = "{\"success\":true,\"valid\":true,\"useCaseId\":\"document-summary\",\"outputFormat\":\"TEXT\","
                + "\"finalOutput\":\"Chapter 9 says ...\",\"artifacts\":[{\"type\":\"SOURCE\",\"id\":\"rom-9-3\","
                + "\"score\":0.82,\"text\":\"text of the passage\"}],\"errors\":[],\"trace\":{\"traceId\":\"t-5c1e\","
                + "\"flowName\":\"full-rag\",\"orchestrationMode\":\"FULL_RAG\",\"events\":[{\"operator\":\"retrieve\","
                + "\"type\":\"COMPLETED\",\"durationMs\":38},{\"operator\":\"generate\",\"type\":\"COMPLETED\","
                + "\"durationMs\":1200}]},\"auditResponse\":{\"validation\":\"PASSED\",\"security\":\"ALLOWED\","
                + "\"quality\":{\"groundedness\":0.91}}}";
        assertEquals(answer(), fromJson(json, RagResponseDTO.class));
        assertEquals(json, toJson(answer()));
        assertValid(answer());
        assertFalse(answer().hasErrors());
        assertEquals(1_238, answer().trace().totalDurationMs());
    }

    @Test
    void failedRunWithEngineErrors() {
        RagResponseDTO failed = new RagResponseDTO(false, false, "document-summary", null, null, List.of(),
                List.of(new RagErrorDTO("LOW_RECALL", "only 1 source above threshold", "WARNING"),
                        new RagErrorDTO("ABORTED", "LLM timeout", "ERROR")), null, null);
        assertEquals(failed, roundTrip(failed, RagResponseDTO.class));
        assertValid(failed);
        assertTrue(failed.hasErrors());
        assertEquals("{\"success\":false,\"valid\":false,\"useCaseId\":\"document-summary\",\"artifacts\":[],"
                + "\"errors\":[{\"code\":\"LOW_RECALL\",\"message\":\"only 1 source above threshold\","
                + "\"severity\":\"WARNING\"},{\"code\":\"ABORTED\",\"message\":\"LLM timeout\",\"severity\":\"ERROR\"}]}",
                toJson(failed));
    }

    @Test
    void isTheResultOfARagQueryJob() {
        JobResultDTO job = new JobResultDTO("42", "RAG_QUERY", "COMPLETED", answer(), null, "2026-12-05T12:00:02Z");
        JobResultDTO read = fromJson(toJson(job), JobResultDTO.class);
        assertEquals(answer(), mapper().convertValue(read.result(), RagResponseDTO.class));
    }

    @Test
    void partsAreValidatedInCascade() {
        RagResponseDTO bad = new RagResponseDTO(true, true, "", null, null,
                List.of(new RagArtifactDTO("", "x".repeat(201), 0.5, null)),
                List.of(new RagErrorDTO("C", " ", "WARNING")),
                new RagTraceDTO("t", "", null, List.of(new RagTraceEventDTO("op", "", -1))), null);
        assertEquals(Set.of("useCaseId", "artifacts[0].type", "artifacts[0].id", "errors[0].message",
                "trace.flowName", "trace.events[0].type", "trace.events[0].durationMs"), violatedFields(bad));
        assertEquals(Set.of("artifacts", "errors"),
                violatedFields(new RagResponseDTO(true, true, "uc", null, null, null, null, null, null)));
        assertEquals(Set.of("events"), violatedFields(new RagTraceDTO("t", "f", null, null)));
        assertEquals(0, new RagTraceDTO("t", "f", null, null).totalDurationMs());
    }
}
