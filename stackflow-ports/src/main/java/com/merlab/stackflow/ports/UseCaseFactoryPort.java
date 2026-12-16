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
package com.merlab.stackflow.ports;

import com.merlab.stackflow.domain.rag.FactoryCatalog;
import com.merlab.stackflow.domain.rag.FactoryDraft;
import com.merlab.stackflow.domain.rag.RagDocument;
import java.util.List;

/**
 * The UseCase Factory of PegasusRAG (J7): documents become a draft, and later a use case. Without the engine, everything
 * throws {@link com.merlab.stackflow.domain.error.EngineNotInstalledException} (503).
 */
public interface UseCaseFactoryPort {

    /** What a new use case can be made of. */
    FactoryCatalog catalog();

    /**
     * Reads the documents and says what is in them. Nothing is indexed or published.
     *
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException if the engine does not take one of them
     */
    FactoryDraft draft(List<RagDocument> documents);
}
