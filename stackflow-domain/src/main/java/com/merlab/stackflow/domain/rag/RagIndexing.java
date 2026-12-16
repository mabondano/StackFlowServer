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

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Stored files that PegasusRAG shall index (J4.4): they become a new use case that can be asked about them.
 *
 * @param collection id of the new use case
 * @param fileIds    files of {@code /files}
 * @param rebuild    whether it shall replace a use case with this id
 * @param options    for the engine: {@code title}, {@code target} and {@code exampleQuestion}
 */
public record RagIndexing(String collection, List<String> fileIds, boolean rebuild, Map<String, Object> options) {

    public RagIndexing {
        Objects.requireNonNull(collection, "collection");
        fileIds = List.copyOf(fileIds);
        options = options == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(options));
    }
}
