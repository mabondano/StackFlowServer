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

/**
 * Documents that PegasusRAG has read but not published (J7.2).
 *
 * @param publishable whether the engine kept the documents, so that they can be published later
 * @param index       the contents of all documents, as Markdown
 */
public record FactoryDraft(String id, boolean publishable, String index, List<Document> documents) {

    public FactoryDraft {
        documents = List.copyOf(documents);
    }

    /**
     * @param sections how many parts with text it has
     * @param warnings such as {@code No extractable text}, in the words of the engine
     */
    public record Document(String path, int sections, List<String> warnings, List<Reference> references) {
    }

    /**
     * A link in a document.
     *
     * @param target the document it means, if the engine found out
     * @param status such as {@code RESOLVED}
     */
    public record Reference(String href, String target, String status) {
    }
}
