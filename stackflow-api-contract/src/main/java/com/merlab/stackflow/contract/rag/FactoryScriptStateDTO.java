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

/**
 * The script of a research report (J10.2).
 *
 * @param revision         of the script in use; empty if there is none
 * @param previousRevision the one a rollback brings back; empty if there is none
 * @param enableApi        whether it may call PegasusRAG
 */
public record FactoryScriptStateDTO(@NotBlank String useCaseId, @NotBlank String title, @NotNull String revision,
        String language, String name, @NotNull String previousRevision, String previousLanguage, boolean enableApi) {
}
