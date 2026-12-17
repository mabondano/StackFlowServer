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

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Body of {@code POST /rag/factory/publications} (J8.2, ADMIN): a draft becomes a use case.
 *
 * @param draftId         of {@code POST /rag/factory/drafts}
 * @param useCaseId       id of the new use case: small letters and digits, with {@code -} between words
 * @param templateId      optional; a template for documents of {@link FactoryCatalogDTO}. Without it, the one that fits
 *                        {@code recipe} or {@code scripts}, or else questions about the documents
 * @param target          optional; where to search: {@code QDRANT} (default), {@code NEO4J} or {@code HYBRID}
 * @param exampleQuestion optional, one line
 * @param recipe          optional; the steps, for {@code document.compose:v1}
 * @param scripts         optional; they change a research report, one after the other
 */
public record FactoryPublicationRequestDTO(
        @NotBlank @Size(max = 64) String draftId,
        @NotBlank @Size(max = 63) @Pattern(regexp = "[a-z][a-z0-9]*(-[a-z0-9]+)*") String useCaseId,
        @NotBlank @Size(max = 240) String title,
        @Size(max = 100) String templateId,
        @Pattern(regexp = "QDRANT|NEO4J|HYBRID") String target,
        @Pattern(regexp = "\\P{Cntrl}{1,400}") String exampleQuestion,
        @Size(max = FactoryRecipeDTO.MAX_STEPS) List<@Valid @NotNull FactoryStepDTO> recipe,
        @Size(max = 3) List<@Valid @NotNull FactoryScriptDTO> scripts) {
}
