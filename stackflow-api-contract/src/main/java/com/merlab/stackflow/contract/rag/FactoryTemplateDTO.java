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

/**
 * A kind of use case in {@link FactoryCatalogDTO}.
 *
 * @param installed whether PegasusRAG can run it
 * @param documents whether a draft of documents can become a use case of it
 */
public record FactoryTemplateDTO(@NotBlank String id, String family, boolean installed, boolean documents) {
}
