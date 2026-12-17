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

import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.rag.Conversation;
import com.merlab.stackflow.domain.rag.RagDocument;
import com.merlab.stackflow.domain.rag.RagIndexing;
import com.merlab.stackflow.domain.rag.RagQuery;
import com.merlab.stackflow.domain.rag.RagResult;
import com.merlab.stackflow.domain.rag.RagTool;
import com.merlab.stackflow.domain.rag.RagUseCase;
import com.merlab.stackflow.domain.rag.RunLog;
import java.util.List;
import java.util.Map;

/**
 * The only door to PegasusRAG, which is optional (DISENO_CLASES_REST §3.4, DA-024, step J1.1). Pegasus and MerLabCore
 * never call each other.
 *
 * <p>Every method but {@link #installed} and {@link #health} may throw
 * {@link com.merlab.stackflow.domain.error.EngineNotInstalledException} (503),
 * {@link com.merlab.stackflow.domain.error.EngineUnavailableException} (503) if the engine or something it needs cannot
 * be reached, and {@link com.merlab.stackflow.domain.error.UpstreamTimeoutException} (504).</p>
 */
public interface PegasusRagPort {

    /** Name of this engine in {@code /health/ready} and {@code /info}. */
    String ENGINE = "pegasus";

    /** Whether this server was built with PegasusRAG. */
    boolean installed();

    /** State of the engine and of its parts. Never throws. */
    EngineHealth health();

    /** Starts the engine again, so it reads its configuration once more; a running question gets its answer. */
    EngineHealth reload();

    /** The use cases that can be asked, in the order of the engine. */
    List<RagUseCase> useCases();

    /** Names of the registered flows, sorted. */
    List<String> flows();

    /**
     * Asks one question and waits for the answer.
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException if there is no such use case
     */
    RagResult query(RagQuery query, JobContext context);

    /**
     * Runs a technical scenario.
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException if there is none with this name
     */
    RagResult runScenario(String name, JobContext context);

    /**
     * Indexes the files as a new use case and says what was done.
     *
     * @param documents the files of {@code indexing}, in its order
     * @throws com.merlab.stackflow.domain.error.CapabilityNotSupportedException if the engine has no place for files
     * @throws com.merlab.stackflow.domain.error.ConflictException               if it refuses the id
     */
    Map<String, Object> index(RagIndexing indexing, List<RagDocument> documents, JobContext context);

    /** The MiniTools. */
    List<RagTool> tools();

    /**
     * Runs a MiniTool.
     *
     * @param content bytes for a tool that writes such a file; may be {@code null}
     * @throws com.merlab.stackflow.domain.error.NotFoundException            if there is none with this id
     * @throws com.merlab.stackflow.domain.error.UnprocessableResultException if it fails
     */
    RagTool.Result runTool(String id, Map<String, String> parameters, byte[] content);

    /**
     * All conversations.
     *
     * @throws com.merlab.stackflow.domain.error.CapabilityNotSupportedException (409) if the engine cannot list them
     */
    List<Conversation> conversations();

    /** One conversation; an unknown one is no error. */
    Conversation conversation(String sessionId);

    /** The last messages of a conversation; none if it is unknown. */
    Conversation.Messages messages(String sessionId, int limit);

    /**
     * Forgets a conversation.
     *
     * @throws com.merlab.stackflow.domain.error.CapabilityNotSupportedException (409) if the engine keeps none
     */
    Conversation clearConversation(String sessionId);

    /** The newest logs, without their entries. */
    List<RunLog> runLogs(int limit);

    /**
     * One log with its entries.
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException if there is none with this name
     */
    RunLog runLog(String id);

    /** The text of a log, as the engine wrote it; throws like {@link #runLog}. */
    String runLogText(String id);

    /** What the engine reads out of a log; throws like {@link #runLog}. */
    RunLog.Analysis analyzeRunLog(String id);
}
