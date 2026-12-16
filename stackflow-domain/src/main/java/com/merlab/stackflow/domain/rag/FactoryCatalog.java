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
 * What a new use case of PegasusRAG can be made of (J7.1).
 *
 * @param publishing  whether drafts are kept and can be published: the engine has MinIO and its registry
 * @param templates   the kinds of use cases
 * @param maxSteps    most steps of a recipe
 * @param operations  the steps a recipe can have
 * @param languages   languages of scripts; empty without their workers
 * @param scriptTypes what a script can take as a step; it gives back the same type
 */
public record FactoryCatalog(boolean publishing, List<Template> templates, int maxSteps, List<Operation> operations,
        List<Language> languages, List<String> scriptTypes) {

    public FactoryCatalog {
        templates = List.copyOf(templates);
        operations = List.copyOf(operations);
        languages = List.copyOf(languages);
        scriptTypes = List.copyOf(scriptTypes);
    }

    /** @param documents whether a draft can become a use case of this template */
    public record Template(String id, String family, boolean installed, boolean documents) {
    }

    /** A step: it takes the result of the step before, so the types must fit. */
    public record Operation(String id, String inputType, String outputType, List<String> requiredParameters,
            List<String> optionalParameters) {
    }

    /** @param suffix ending of its files, such as {@code .py} */
    public record Language(String id, String label, String suffix) {
    }
}
