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

import jakarta.validation.constraints.NotNull;
import java.util.Map;

/**
 * What a tool did.
 *
 * @param message  its answer
 * @param metadata what else it says
 * @param ref      the file it made, such as {@code file:12}; missing if it made none
 */
public record RagToolResultDTO(@NotNull String message, @NotNull Map<String, String> metadata, String ref) {
}
