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
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

/**
 * A step of a recipe (J9): an operation of {@link FactoryCatalogDTO} or a script.
 *
 * @param operationId id of the operation; without it there is a {@code script}
 * @param parameters  its parameters; each one is a list of texts
 * @param script      without it there is an {@code operationId}
 */
public record FactoryStepDTO(
        @Size(max = 100) String operationId,
        Map<String, List<@Size(max = 400) String>> parameters,
        @Valid FactoryScriptDTO script) {
}
