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

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code POST /rag/query}: one question to PegasusRAG (optional engine, profile {@code pegasus};
 * 503 {@code ENGINE_NOT_INSTALLED} without it). Same shape as the reference {@code QueryRequest}
 * (DISENO_CLASES_REST §3.2), own code.
 *
 * <p>{@code useCaseId} is one of {@code GET /rag/usecases}. {@code sessionId} groups the questions of one
 * conversation, so the engine can use its memory ({@code /rag/conversations/{sessionId}}); the client chooses
 * it. {@code orchestrationMode} is optional: without it the use case's default flow runs.</p>
 *
 * <p>The values of {@code orchestrationMode} are not fixed here: whether the API takes only Pegasus' own modes
 * ({@code LLM_DIRECT}, {@code SIMPLE_RAG}, {@code FULL_RAG}, {@code DIAGNOSTIC_SMOKE}) or also aliases is the
 * open decision O1 (step J3.1). The contract only checks the shape; an unknown mode is a 400 from the server.</p>
 *
 * <p>Example: {@code {"useCaseId":"uc-a0","sessionId":"s-2026-12-05-01","userInput":"What does chapter 3 say
 * about tempo?","orchestrationMode":"FULL_RAG"}}</p>
 *
 * @param useCaseId         use case id, at most 100 characters
 * @param sessionId         conversation id chosen by the client, without spaces, at most 100 characters
 * @param userInput         the question, at most {@value #MAX_INPUT_LENGTH} characters
 * @param orchestrationMode mode in upper case, e.g. {@code FULL_RAG}; optional
 */
public record RagRequestDTO(
        @NotBlank @Size(max = 100) String useCaseId,
        @NotBlank @Size(max = 100) @Pattern(regexp = "\\S+") String sessionId,
        @NotBlank @Size(max = MAX_INPUT_LENGTH) String userInput,
        @Pattern(regexp = MODE_PATTERN) String orchestrationMode) {

    /** Longest question accepted. */
    public static final int MAX_INPUT_LENGTH = 20_000;

    /** Shape of a mode: upper-case letters, digits and underscores, at most 50 characters. */
    public static final String MODE_PATTERN = "[A-Z][A-Z0-9_]{0,49}";

    /** A request that runs the use case's default flow. */
    public static RagRequestDTO of(String useCaseId, String sessionId, String userInput) {
        return new RagRequestDTO(useCaseId, sessionId, userInput, null);
    }
}
