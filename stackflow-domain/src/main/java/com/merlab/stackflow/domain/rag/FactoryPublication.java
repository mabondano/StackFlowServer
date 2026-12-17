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
import java.util.Map;
import java.util.Objects;

/**
 * How a draft becomes a use case of PegasusRAG (J8.2).
 *
 * @param useCaseId       id of the new use case
 * @param templateId      {@code null}: the one that fits the recipe or the scripts, or else questions and answers
 * @param target          where to search, {@code QDRANT}, {@code NEO4J} or {@code HYBRID}; {@code null} for QDRANT
 * @param exampleQuestion may be {@code null}
 * @param recipe          steps of a use case made of steps (J9); otherwise empty
 * @param scripts         scripts of a research report (J10), one after the other; otherwise empty
 */
public record FactoryPublication(String draftId, String useCaseId, String title, String templateId, String target,
        String exampleQuestion, List<Step> recipe, List<Script> scripts) {

    public FactoryPublication {
        Objects.requireNonNull(draftId, "draftId");
        Objects.requireNonNull(useCaseId, "useCaseId");
        Objects.requireNonNull(title, "title");
        recipe = recipe == null ? List.of() : List.copyOf(recipe);
        scripts = scripts == null ? List.of() : List.copyOf(scripts);
    }

    /** An operation of the catalog with its parameters, or a script. */
    public record Step(String operationId, Map<String, List<String>> parameters, Script script) {

        public Step {
            parameters = parameters == null ? Map.of() : Map.copyOf(parameters);
        }
    }

    /**
     * @param language      id of a language of the catalog
     * @param name          name of the file, with the ending of the language
     * @param inputType     what it takes; only for a step of a recipe
     * @param outputType    what it gives; only for a step of a recipe
     * @param enableApi     whether it may call the engine
     * @param grantEvidence whether it may read the passages of the report; needs {@code enableApi}
     * @param bindToCorpus  whether it only works with the documents of this draft
     */
    public record Script(String language, String name, String source, String inputType, String outputType,
            boolean enableApi, boolean grantEvidence, boolean bindToCorpus) {
    }
}
