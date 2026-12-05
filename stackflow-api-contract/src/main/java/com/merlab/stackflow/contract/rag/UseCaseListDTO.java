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
 * Response of {@code GET /rag/usecases}: the use cases of the engine, wrapped as in the reference
 * {@code UseCaseResponse} ({@code {"useCases":[...]}}). Not paged: the registry is small.
 *
 * <p>Example: {@code {"useCases":[{"id":"document-summary","title":"Document summary","tags":[]}]}}</p>
 *
 * @param useCases the use cases, in the engine's order
 */
public record UseCaseListDTO(
        @NotNull List<@NotNull @Valid UseCaseDTO> useCases) {

    /** The use case with this id, or {@code null}. */
    public UseCaseDTO find(String id) {
        if (useCases == null || id == null) {
            return null;
        }
        return useCases.stream().filter(u -> u != null && id.equals(u.id())).findFirst().orElse(null);
    }
}
