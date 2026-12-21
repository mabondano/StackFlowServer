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
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * A PegasusRAG use case, an item of {@link UseCaseListDTO} ({@code GET /rag/usecases}). Same shape as the
 * reference {@code UseCaseItem} (DISENO_CLASES_REST §3.2), own code.
 *
 * <p>Use cases are read from the engine's registry; StackFlow does not create them. {@code id} is what
 * {@link RagRequestDTO#useCaseId()} takes. {@code type} and {@code tags} come from the engine and are not fixed
 * here.</p>
 *
 * <p>Example: {@code {"id":"document-summary","title":"Document summary","description":"Answers from one
 * document","type":"DOCUMENT","defaultFlow":"full-rag","tags":["document","summary"],
 * "exampleQuestion":"What is this document about?"}}</p>
 *
 * @param id          use case id, at most 100 characters
 * @param title       short title
 * @param description what it does; optional
 * @param type        family, e.g. {@code DOCUMENT} or {@code MUSIC}; optional
 * @param defaultFlow flow that runs when the request gives no mode; optional
 * @param tags        free labels; empty when none
 * @param exampleQuestion a question to try it with; optional
 */
public record UseCaseDTO(
        @NotBlank @Size(max = 100) String id,
        @NotBlank String title,
        String description,
        String type,
        String defaultFlow,
        @NotNull List<@NotBlank String> tags,
        String exampleQuestion) {
}
