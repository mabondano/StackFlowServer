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

import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.rag.RagDocument;
import com.merlab.stackflow.domain.rag.RagIndexing;
import com.merlab.stackflow.domain.rag.RagSource;
import com.merlab.stackflow.domain.rag.RagUpload;
import java.util.List;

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
     * Checks that PegasusRAG can read these files.
     *
     * @return the files, in the same order
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException if an id is no stored file, or PegasusRAG does
     *                                                                     not take such a file
     */
    default List<RagDocument> checkFiles(List<String> fileIds) {
        return checkUploads(fileIds.stream().map(id -> new RagUpload(id, null)).toList());
    }

    /** As {@link #checkFiles}, for files with folders: two may have the same name in different ones. */
    List<RagDocument> checkUploads(List<RagUpload> uploads);

    /**
     * Checks that PegasusRAG can index these files under this id.
     *
     * @return the files, in the order of the request
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException if an id is no stored file, or PegasusRAG does
     *                                                                     not take such a file
     * @throws com.merlab.stackflow.domain.error.ConflictException         if there is a use case with this id
     */
    List<RagDocument> checkIndexing(RagIndexing indexing);

    /** @throws com.merlab.stackflow.domain.error.ConflictException if there is a use case with this id */
    void checkFree(String useCaseId);

    /**
     * The file a question is about (J11.3).
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException if there is none, or it belongs to another user
     */
    RagDocument file(String username, String id);

    /** Stores what PegasusRAG made as files of this user (J11.2); each becomes a {@code FILE} source. */
    List<RagSource> store(String username, List<RagDocument> made);

    /**
     * Saves the answer of a finished job (J5.2), so that a pipeline can load it. It is the only way from PegasusRAG to
     * MerLabCore.
     *
     * @param format  {@code JSON} or {@code CSV}
     * @param dataset whether it becomes a dataset; otherwise a file
     * @param name    of the dataset or file; {@code null} or blank for one with the id of the job
     * @return the reference of what is new, such as {@code dataset:14}
     * @throws com.merlab.stackflow.domain.error.NotFoundException            if there is no such job, or it is not yours
     * @throws com.merlab.stackflow.domain.error.ConflictException            if it is no question that has its answer
     * @throws com.merlab.stackflow.domain.error.UnprocessableResultException if the answer has no numbers for a dataset
     */
    String export(String username, boolean admin, JobId id, String format, boolean dataset, String name);
}
