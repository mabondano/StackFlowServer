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
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.rag.RagIndexing;
import com.merlab.stackflow.ports.PegasusRagPort;
import com.merlab.stackflow.storage.file.FileStorageService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;

/** {@link PegasusRagService}. */
@ApplicationScoped
public class PegasusRagServiceBean implements PegasusRagService {

    private final PegasusRagPort pegasus;
    private final FileStorageService files;

    @Inject
    public PegasusRagServiceBean(PegasusRagPort pegasus, FileStorageService files) {
        this.pegasus = pegasus;
        this.files = files;
    }

    @Override
    public void requireInstalled() {
        if (!pegasus.installed()) {
            throw new EngineNotInstalledException(PegasusRagPort.ENGINE);
        }
    }

    @Override
    public void checkUseCase(String useCaseId) {
        if (pegasus.useCases().stream().noneMatch(useCase -> useCase.id().equals(useCaseId))) {
            throw new NotFoundException("Use case of PegasusRAG not found: " + useCaseId);
        }
    }

    @Override
    public void checkIndexing(RagIndexing indexing) {
        for (String id : indexing.fileIds()) {
            if (!id.matches("[1-9][0-9]{0,17}") || !files.exists(Long.parseLong(id))) {
                throw new ValidationFailedException("Request is invalid",
                        List.of(new ErrorDetail("fileIds", "there is no file " + id)));
            }
        }
    }
}
