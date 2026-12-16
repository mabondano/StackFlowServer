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
import java.util.List;

/**
 * A document of {@link FactoryDraftDTO}.
 *
 * @param path     name of the file
 * @param sections how many parts with text it has; with 0 it cannot be asked about
 * @param warnings in the words of PegasusRAG, such as {@code No extractable text}
 */
public record FactoryDocumentDTO(
        @NotBlank String path,
        int sections,
        @NotNull List<String> warnings,
        @NotNull List<@Valid FactoryReferenceDTO> references) {
}
