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

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.rag.RagIssue;
import com.merlab.stackflow.domain.rag.RagOutcome;
import com.merlab.stackflow.domain.rag.RagResult;
import com.merlab.stackflow.domain.rag.RagSource;
import com.merlab.stackflow.domain.rag.RagTrace;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Input and result of the {@code RAG_…} jobs as JSON values (J1.4); the fields are those of the DTOs. */
final class RagPayload {

    private RagPayload() {
    }

    static void onlyKnown(Map<String, Object> payload, Set<String> known) {
        payload.keySet().stream().filter(name -> !known.contains(name)).findFirst().ifPresent(name -> {
            throw invalid(name, "unknown field");
        });
    }

    /** A text that must be there. */
    static String text(Map<String, Object> payload, String name, int longest) {
        if (payload.get(name) instanceof String text && !text.isBlank() && text.length() <= longest) {
            return text;
        }
        throw invalid(name, "must be a text of 1 to " + longest + " characters");
    }

    /** @return {@code null} if it is missing */
    static <T> T optional(Map<String, Object> payload, String name, Class<T> type, String expected) {
        Object value = payload.get(name);
        if (value != null && !type.isInstance(value)) {
            throw invalid(name, "must be " + expected);
        }
        return type.cast(value);
    }

    static ValidationFailedException invalid(String field, String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail("payload." + field, message)));
    }

    /** The fields of {@code RagResponseDTO}; what is missing is left out. */
    static Map<String, Object> toMap(RagResult result) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("success", result.outcome() == RagOutcome.COMPLETED);
        map.put("valid", result.valid());
        map.put("useCaseId", result.useCaseId());
        put(map, "outputFormat", result.outputFormat());
        put(map, "finalOutput", result.output());
        map.put("artifacts", result.sources().stream().map(RagPayload::toMap).toList());
        map.put("errors", result.issues().stream().map(RagPayload::toMap).toList());
        if (result.trace() != null) {
            map.put("trace", toMap(result.trace()));
        }
        if (result.audit() != null) {
            Map<String, Object> audit = new LinkedHashMap<>();
            put(audit, "validation", result.audit().validation());
            put(audit, "security", result.audit().security());
            audit.put("quality", result.audit().quality());
            map.put("auditResponse", audit);
        }
        return map;
    }

    private static Map<String, Object> toMap(RagSource source) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", source.type());
        map.put("id", source.id());
        map.put("score", source.score());
        put(map, "text", source.text());
        return map;
    }

    private static Map<String, Object> toMap(RagIssue issue) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("code", issue.code());
        map.put("message", issue.message());
        map.put("severity", issue.severity());
        return map;
    }

    private static Map<String, Object> toMap(RagTrace trace) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("traceId", trace.traceId());
        map.put("flowName", trace.flowName());
        put(map, "orchestrationMode", trace.mode());
        map.put("events", trace.events().stream().map(event -> {
            Map<String, Object> one = new LinkedHashMap<>();
            one.put("operator", event.operator());
            one.put("type", event.type());
            one.put("durationMs", event.durationMs());
            return one;
        }).toList());
        return map;
    }

    private static void put(Map<String, Object> map, String name, Object value) {
        if (value != null) {
            map.put(name, value);
        }
    }
}
