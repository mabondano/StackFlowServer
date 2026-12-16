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
 * Body of {@code POST /rag/indexing} (ADMIN): stored files become a new use case of PegasusRAG that can be asked about
 * them. The server answers {@code 202} with a {@code RAG_INDEXING} job; the indexing runs in the engine, never in
 * MerLabCore.
 *
 * <p>The files are uploaded first ({@code POST /files}) and named here by id. PegasusRAG reads txt, md, html and pdf, at
 * most 20 MB each and 100 MB together. It can neither add files to a use case nor replace one: an id that exists is
 * {@code 409}, also with {@code rebuild}.</p>
 *
 * <p>Example: {@code {"collection":"pump-manuals","fileIds":["7","8"],"options":{"title":"Pump manuals"}}}</p>
 *
 * @param collection id of the new use case: small letters and digits, with {@code -} between words, at most 63
 * @param fileIds    stored files to index, 1 to {@value #MAX_FILES}
 * @param rebuild    optional; changes nothing yet
 * @param options    optional texts: {@code title}, {@code exampleQuestion} and {@code target}, where to search:
 *                   {@code QDRANT} (default), {@code NEO4J} or {@code HYBRID}
 */
public record RagIndexingDTO(
        @NotBlank @Size(max = 63) @Pattern(regexp = "[a-z][a-z0-9]*(-[a-z0-9]+)*") String collection,
        @NotEmpty @Size(max = MAX_FILES) List<@NotBlank @Size(max = 64) String> fileIds,
        Boolean rebuild,
        Map<String, Object> options) {

    /** Most files in one indexing request. */
    public static final int MAX_FILES = 500;

    /** A request with these files and no options. */
    public static RagIndexingDTO add(String collection, String... fileIds) {
        return new RagIndexingDTO(collection, List.of(fileIds), null, null);
    }

    /** {@code rebuild}, or {@code false} when not given. */
    public boolean rebuildOrDefault() {
        return rebuild != null && rebuild;
    }
}
