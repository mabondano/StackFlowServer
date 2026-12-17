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

import java.util.Objects;

/**
 * A piece the engine used or made for an answer.
 *
 * @param type  kind, for example {@link #SOURCE}
 * @param id    its id in the engine
 * @param score relevance given by the engine, 0 if it gives none
 * @param text  its text; may be {@code null}
 */
public record RagSource(String type, String id, double score, String text) {

    /** A passage that was found. */
    public static final String SOURCE = "SOURCE";

    /** A file the run made (J11.2): the id is its reference in {@code /files}, the text its name. */
    public static final String FILE = "FILE";

    public RagSource {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(id, "id");
    }
}
