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
import jakarta.validation.constraints.Size;

/**
 * One piece the engine used or produced for an answer, an item of {@link RagResponseDTO#artifacts()}: typically a
 * retrieved source passage ({@code type=SOURCE}) with its relevance score.
 *
 * <p>The types and the score scale come from PegasusRAG and are not fixed by the contract.</p>
 *
 * <p>Example: {@code {"type":"SOURCE","id":"rom-9-3","score":0.82,"text":"..."}}</p>
 *
 * @param type  kind of artifact, e.g. {@code SOURCE}
 * @param id    id of the artifact in the engine, at most 200 characters
 * @param score relevance given by the engine
 * @param text  its text; optional
 */
public record RagArtifactDTO(
        @NotBlank String type,
        @NotBlank @Size(max = 200) String id,
        double score,
        String text) {
}
