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
package com.merlab.stackflow.domain.rag;

import java.util.List;
import java.util.Objects;

/**
 * A use case of PegasusRAG. Those of MerLabCore are {@code domain.usecase}.
 *
 * @param id          its id, used in a {@link RagQuery}
 * @param title       short title
 * @param description what it does; may be {@code null}
 * @param type        family, for example {@code DOCUMENT}; may be {@code null}
 * @param defaultFlow flow that runs without a mode; may be {@code null}
 * @param tags        free labels
 * @param exampleQuestion a question to try it with; may be {@code null}
 */
public record RagUseCase(String id, String title, String description, String type, String defaultFlow,
        List<String> tags, String exampleQuestion) {

    public RagUseCase {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(title, "title");
        tags = tags == null ? List.of() : List.copyOf(tags);
    }
}
