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
import jakarta.validation.constraints.Size;

/**
 * A script of a research report or of a recipe (J10).
 *
 * @param language      id of a language of {@link FactoryCatalogDTO}
 * @param name          name of its file, with the ending of the language
 * @param source        the script itself
 * @param inputType     only in a recipe: what it takes, one of {@link FactoryCatalogDTO#scriptTypes()}
 * @param outputType    only in a recipe: what it gives
 * @param enableApi     whether it may call PegasusRAG; in a recipe only for {@code report-draft}
 * @param grantEvidence whether it may read the passages of the report; needs {@code enableApi}
 * @param bindToCorpus  whether it only works with the documents of this use case; not for several scripts of a report
 */
public record FactoryScriptDTO(
        @NotBlank @Size(max = 20) String language,
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = MAX_SOURCE) String source,
        @Size(max = 100) String inputType,
        @Size(max = 100) String outputType,
        boolean enableApi,
        boolean grantEvidence,
        boolean bindToCorpus) {

    /** Longest script. */
    public static final int MAX_SOURCE = 64 * 1024;
}
