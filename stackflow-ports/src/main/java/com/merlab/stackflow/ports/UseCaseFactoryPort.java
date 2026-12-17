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

import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.rag.FactoryCatalog;
import com.merlab.stackflow.domain.rag.FactoryDraft;
import com.merlab.stackflow.domain.rag.FactoryPublication;
import com.merlab.stackflow.domain.rag.FactoryPublished;
import com.merlab.stackflow.domain.rag.RagDocument;
import java.util.List;
import java.util.Map;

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

    /**
     * Checks a recipe without publishing anything (J9.2).
     *
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException if it would not work; the message says why
     */
    void checkRecipe(List<FactoryPublication.Step> recipe);

    /**
     * Indexes a draft and publishes it as a use case.
     *
     * @return what was done
     * @throws com.merlab.stackflow.domain.error.ConflictException if the engine refuses it
     */
    Map<String, Object> publish(FactoryPublication publication, JobContext context);

    /** The use cases that were published, also those that are being taken back. */
    List<FactoryPublished.Entry> publications();

    /**
     * Says what a deletion would remove.
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException if it is no published use case
     */
    FactoryPublished.Deletion deletion(String useCaseId);

    /**
     * Takes a use case out of service; its data stays until {@link #cleanup}.
     *
     * @param confirm  must be the id of the use case
     * @param revision of the {@link #deletion} the user has seen
     * @throws com.merlab.stackflow.domain.error.ConflictException if it was changed since
     */
    void deactivate(String useCaseId, String confirm, String revision);

    /**
     * Removes the data of a use case that is out of service; a step that failed can be repeated.
     *
     * @throws com.merlab.stackflow.domain.error.ConflictException if it is in service
     */
    FactoryPublished.Cleanup cleanup(String useCaseId);

    /**
     * The script of a research report (J10.2).
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException if it is no published report
     */
    FactoryPublished.ScriptState script(String useCaseId);

    /**
     * Gives a report another script.
     *
     * @param revision of the script the user has seen; empty if there was none
     * @param script   {@code null} to bring back the one before
     */
    FactoryPublished.ScriptState changeScript(String useCaseId, String revision, FactoryPublication.Script script);
}
