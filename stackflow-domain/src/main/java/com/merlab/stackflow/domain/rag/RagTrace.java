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
 * How the engine made an answer.
 *
 * @param traceId  id of the run
 * @param flowName flow or use case that ran
 * @param mode     orchestration mode; may be {@code null}
 * @param events   what its operators did, in order
 */
public record RagTrace(String traceId, String flowName, String mode, List<Event> events) {

    /**
     * One operator of the flow.
     *
     * @param operator   its name
     * @param type       what happened, as the engine names it
     * @param durationMs how long it took
     */
    public record Event(String operator, String type, long durationMs) {

        public Event {
            Objects.requireNonNull(operator, "operator");
            Objects.requireNonNull(type, "type");
        }
    }

    public RagTrace {
        Objects.requireNonNull(traceId, "traceId");
        Objects.requireNonNull(flowName, "flowName");
        events = events == null ? List.of() : List.copyOf(events);
    }
}
