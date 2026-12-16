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
package com.merlab.stackflow.application.rag;

import com.merlab.stackflow.domain.rag.RagIndexing;

/**
 * What is checked before PegasusRAG gets work (J1.2), so a mistake is answered at once and gives no failed job. The
 * engine itself is {@link com.merlab.stackflow.ports.PegasusRagPort}.
 */
public interface PegasusRagService {

    /** @throws com.merlab.stackflow.domain.error.EngineNotInstalledException (503) if this server has no PegasusRAG */
    void requireInstalled();

    /**
     * Checks that the use case can be asked.
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException if the engine does not have it
     */
    void checkUseCase(String useCaseId);

    /**
     * Checks that the files are there.
     *
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException if an id is no stored file
     */
    void checkIndexing(RagIndexing indexing);
}
