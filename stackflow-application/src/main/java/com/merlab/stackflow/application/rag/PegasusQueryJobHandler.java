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

import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.domain.rag.RagQuery;
import com.merlab.stackflow.domain.rag.RagResult;
import com.merlab.stackflow.domain.rag.RagSource;
import com.merlab.stackflow.jobs.ExecutionLane;
import com.merlab.stackflow.jobs.JobHandler;
import com.merlab.stackflow.ports.PegasusRagPort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * {@code RAG_QUERY} (J1.4): one question to PegasusRAG. Payload: the fields of {@code RagRequestDTO}; result: those of
 * {@code RagResponseDTO}. An answer the engine does not accept itself is still a result, with {@code valid=false}.
 */
@ApplicationScoped
public class PegasusQueryJobHandler implements JobHandler {

    private static final String USE_CASE = "useCaseId";
    private static final String SESSION = "sessionId";
    private static final String INPUT = "userInput";
    private static final String MODE = "orchestrationMode";
    private static final int MAX_ID = 100;
    private static final int MAX_INPUT = 20_000;

    private final PegasusRagPort pegasus;
    private final PegasusRagService service;

    @Inject
    public PegasusQueryJobHandler(PegasusRagPort pegasus, PegasusRagService service) {
        this.pegasus = pegasus;
        this.service = service;
    }

    @Override
    public JobType type() {
        return JobType.RAG_QUERY;
    }

    @Override
    public ExecutionLane lane() {
        return ExecutionLane.PARALLEL;
    }

    @Override
    public void validate(Map<String, Object> payload) {
        service.requireInstalled();
        service.checkUseCase(toQuery(payload).useCaseId());
    }

    private static RagQuery toQuery(Map<String, Object> payload) {
        RagPayload.onlyKnown(payload, Set.of(USE_CASE, SESSION, INPUT, MODE));
        return new RagQuery(RagPayload.text(payload, USE_CASE, MAX_ID), RagPayload.text(payload, SESSION, MAX_ID),
                RagPayload.text(payload, INPUT, MAX_INPUT), RagPayload.optional(payload, MODE, String.class, "a text"));
    }

    @Override
    public JobResult execute(Map<String, Object> payload, JobContext context) {
        RagQuery query = toQuery(payload);
        context.emit(JobEvent.of(Instant.now(), query.useCaseId(), "STARTED", null));
        if (query.input().strip().matches("file:[0-9]+")) {
            query = query.about(service.file(context.username(), query.input().strip().substring("file:".length())));
        }
        RagResult result = pegasus.query(query, context);
        if (!result.files().isEmpty()) {
            List<RagSource> sources = new ArrayList<>(result.sources());
            sources.addAll(service.store(context.username(), result.files()));
            result = result.with(sources, null);
        }
        if (result.trace() != null) {
            // The engine tells its steps only at the end
            result.trace().events().forEach(step -> context.emit(
                    JobEvent.of(Instant.now(), step.operator(), step.type(), step.durationMs() + " ms")));
        }
        context.emit(JobEvent.of(Instant.now(), query.useCaseId(), result.outcome().name(), null));
        return JobResult.success(RagPayload.toMap(result));
    }
}
