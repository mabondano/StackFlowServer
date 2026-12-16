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
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Answer of {@code GET /rag/factory/catalog} (J7.1): what a new use case of PegasusRAG can be made of.
 *
 * @param publishing  whether a draft can be published; PegasusRAG needs MinIO and PostgreSQL for that
 * @param templates   the kinds of use cases
 * @param maxSteps    most steps of a recipe
 * @param operations  the steps a recipe can have
 * @param languages   languages of scripts; empty if PegasusRAG has no workers for them
 * @param scriptTypes what a script in a recipe can take; it gives back the same type
 */
public record FactoryCatalogDTO(
        boolean publishing,
        @NotNull List<@Valid FactoryTemplateDTO> templates,
        int maxSteps,
        @NotNull List<@Valid FactoryOperationDTO> operations,
        @NotNull List<@Valid FactoryLanguageDTO> languages,
        @NotNull List<String> scriptTypes) {
}
