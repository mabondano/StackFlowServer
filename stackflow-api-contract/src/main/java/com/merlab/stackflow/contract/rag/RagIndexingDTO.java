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
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

/**
 * Body of {@code POST /rag/indexing} (ADMIN): indexes stored files into a PegasusRAG collection. The server
 * answers {@code 202} with a {@code RAG_INDEXING} job; the indexing runs in the engine, never in MerLabCore.
 *
 * <p>The files are uploaded first ({@code POST /files}) and named here by id. With {@code rebuild=true} the
 * collection is emptied first; otherwise the files are added (a file already indexed is indexed again).
 * {@code options} go to the engine as they are (chunking, embedding model…); how the engine indexes is settled in
 * the spike of step J4.4, so this contract only fixes the shape.</p>
 *
 * <p>Example: {@code {"collection":"bible-es","fileIds":["7","8"],"rebuild":false,"options":{"chunkSize":800}}}</p>
 *
 * @param collection name of the collection: lower case, digits, {@code -} and {@code _}, at most 100 characters
 * @param fileIds    stored files to index, 1 to {@value #MAX_FILES}
 * @param rebuild    whether to empty the collection first; optional, {@code false} when missing
 * @param options    engine options; optional
 */
public record RagIndexingDTO(
        @NotBlank @Size(max = 100) @Pattern(regexp = "[a-z0-9][a-z0-9_-]*") String collection,
        @NotEmpty @Size(max = MAX_FILES) List<@NotBlank @Size(max = 64) String> fileIds,
        Boolean rebuild,
        Map<String, Object> options) {

    /** Most files in one indexing request. */
    public static final int MAX_FILES = 1_000;

    /** A request that adds these files to the collection. */
    public static RagIndexingDTO add(String collection, String... fileIds) {
        return new RagIndexingDTO(collection, List.of(fileIds), null, null);
    }

    /** {@code rebuild}, or {@code false} when not given. */
    public boolean rebuildOrDefault() {
        return rebuild != null && rebuild;
    }
}
