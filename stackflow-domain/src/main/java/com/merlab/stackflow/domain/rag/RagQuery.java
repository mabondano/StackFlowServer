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

import java.util.Objects;

/**
 * One question to PegasusRAG (DISENO_CLASES_REST §3.4).
 *
 * @param useCaseId use case that answers
 * @param sessionId conversation chosen by the client
 * @param input     the question
 * @param mode      orchestration mode; {@code null} for the one of the use case
 */
public record RagQuery(String useCaseId, String sessionId, String input, String mode, RagDocument file) {

    public RagQuery {
        Objects.requireNonNull(useCaseId, "useCaseId");
        Objects.requireNonNull(sessionId, "sessionId");
        Objects.requireNonNull(input, "input");
    }

    /** A question about no file. */
    public RagQuery(String useCaseId, String sessionId, String input, String mode) {
        this(useCaseId, sessionId, input, mode, null);
    }

    /** The same question about an image or a sound (J11.3). */
    public RagQuery about(RagDocument document) {
        return new RagQuery(useCaseId, sessionId, input, mode, document);
    }
}
