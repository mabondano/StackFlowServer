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

import com.merlab.stackflow.domain.error.EngineNotInstalledException;
import com.merlab.stackflow.domain.rag.FactoryCatalog;
import com.merlab.stackflow.domain.rag.FactoryDraft;
import com.merlab.stackflow.domain.rag.RagDocument;
import com.merlab.stackflow.ports.PegasusRagPort;
import com.merlab.stackflow.ports.UseCaseFactoryPort;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;

/** The UseCase Factory when the server was built without PegasusRAG (J7.1), like {@link UnavailablePegasusRag}. */
@ApplicationScoped
public class UnavailableUseCaseFactory implements UseCaseFactoryPort {

    @Override
    public FactoryCatalog catalog() {
        throw new EngineNotInstalledException(PegasusRagPort.ENGINE);
    }

    @Override
    public FactoryDraft draft(List<RagDocument> documents) {
        throw new EngineNotInstalledException(PegasusRagPort.ENGINE);
    }
}
