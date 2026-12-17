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
import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.rag.Conversation;
import com.merlab.stackflow.domain.rag.RagDocument;
import com.merlab.stackflow.domain.rag.RagIndexing;
import com.merlab.stackflow.domain.rag.RagQuery;
import com.merlab.stackflow.domain.rag.RagResult;
import com.merlab.stackflow.domain.rag.RagTool;
import com.merlab.stackflow.domain.rag.RagUseCase;
import com.merlab.stackflow.domain.rag.RunLog;
import com.merlab.stackflow.ports.PegasusRagPort;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Map;

/**
 * PegasusRAG when the server was built without it (J1.2, DISENO_CLASES_REST §3.10). The adapter of the {@code pegasus}
 * profile replaces this bean as an enabled CDI alternative.
 *
 * <p>Not installed is no failure: the server stays {@code UP}, and everything under {@code /rag} answers 503
 * {@code ENGINE_NOT_INSTALLED}.</p>
 */
@ApplicationScoped
public class UnavailablePegasusRag implements PegasusRagPort {

    private static EngineNotInstalledException missing() {
        return new EngineNotInstalledException(ENGINE);
    }

    @Override
    public boolean installed() {
        return false;
    }

    @Override
    public EngineHealth health() {
        return EngineHealth.of(ENGINE, HealthState.NOT_INSTALLED);
    }

    @Override
    public EngineHealth reload() {
        throw missing();
    }

    @Override
    public List<RagUseCase> useCases() {
        throw missing();
    }

    @Override
    public List<String> flows() {
        throw missing();
    }

    @Override
    public RagResult query(RagQuery query, JobContext context) {
        throw missing();
    }

    @Override
    public RagResult runScenario(String name, JobContext context) {
        throw missing();
    }

    @Override
    public Map<String, Object> index(RagIndexing indexing, List<RagDocument> documents, JobContext context) {
        throw missing();
    }

    @Override
    public List<RagTool> tools() {
        throw missing();
    }

    @Override
    public RagTool.Result runTool(String id, Map<String, String> parameters, byte[] content) {
        throw missing();
    }

    @Override
    public List<Conversation> conversations() {
        throw missing();
    }

    @Override
    public Conversation conversation(String sessionId) {
        throw missing();
    }

    @Override
    public Conversation.Messages messages(String sessionId, int limit) {
        throw missing();
    }

    @Override
    public Conversation clearConversation(String sessionId) {
        throw missing();
    }

    @Override
    public List<RunLog> runLogs(int limit) {
        throw missing();
    }

    @Override
    public RunLog runLog(String id) {
        throw missing();
    }

    @Override
    public String runLogText(String id) {
        throw missing();
    }

    @Override
    public RunLog.Analysis analyzeRunLog(String id) {
        throw missing();
    }
}
