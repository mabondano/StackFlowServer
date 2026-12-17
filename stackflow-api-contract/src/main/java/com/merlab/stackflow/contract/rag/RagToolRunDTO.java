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
import jakarta.validation.constraints.Size;
import java.util.Map;

/**
 * Body of {@code POST /rag/tools/{id}/runs}.
 *
 * @param parameters texts; {@code contentBase64} holds the bytes for {@code save-midi-file}
 */
public record RagToolRunDTO(
        @NotNull @Size(max = 20) Map<@Size(max = 100) String, @NotNull @Size(max = MAX_TEXT) String> parameters) {

    /** Longest parameter. */
    public static final int MAX_TEXT = 2_000_000;
}
