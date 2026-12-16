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
package com.merlab.stackflow.domain.rag;

import java.util.List;
import java.util.Objects;

/**
 * The log that PegasusRAG wrote about one run.
 *
 * @param id         its name, never a path
 * @param flowName   flow that ran; may be {@code null}
 * @param useCaseId  use case that ran; may be {@code null}
 * @param status     state of the run, as the engine names it
 * @param startedAt  when it started, as the log says it; may be {@code null}
 * @param durationMs how long it took
 * @param entries    its lines; empty in a list of logs
 */
public record RunLog(String id, String flowName, String useCaseId, String status, String startedAt, long durationMs,
        List<Entry> entries) {

    /**
     * One line of a log.
     *
     * @param seq       position, from 1
     * @param timestamp when; may be {@code null}
     * @param level     for example {@code INFO}
     * @param operator  who wrote it; may be {@code null}
     * @param message   the text
     */
    public record Entry(long seq, String timestamp, String level, String operator, String message) {

        public Entry {
            Objects.requireNonNull(level, "level");
            Objects.requireNonNull(message, "message");
        }
    }

    /**
     * What the engine reads out of a log.
     *
     * @param id              name of the log
     * @param runId           may be {@code null}, like every text but {@code id} and {@code status}
     * @param timestamp       when it ran
     * @param useCaseId       use case
     * @param sessionId       conversation
     * @param command         what was asked
     * @param status          state of the run
     * @param valid           whether the engine accepted its answer
     * @param durationMs      how long it took
     * @param model           LLM
     * @param guardrailStatus result of the guardrails
     * @param sources         what it used
     * @param errors          what went wrong
     */
    public record Analysis(String id, String runId, String timestamp, String useCaseId, String sessionId, String command,
            String status, boolean valid, long durationMs, String model, String guardrailStatus, List<String> sources,
            List<String> errors) {

        public Analysis {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(status, "status");
            sources = sources == null ? List.of() : List.copyOf(sources);
            errors = errors == null ? List.of() : List.copyOf(errors);
        }
    }

    public RunLog {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(status, "status");
        entries = entries == null ? List.of() : List.copyOf(entries);
    }
}
