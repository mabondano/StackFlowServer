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
import com.merlab.stackflow.domain.rag.RagResult;
import com.merlab.stackflow.jobs.ExecutionLane;
import com.merlab.stackflow.jobs.JobHandler;
import com.merlab.stackflow.ports.PegasusRagPort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.Map;
import java.util.Set;

/**
 * {@code RAG_SCENARIO} (J1.4): a technical scenario of PegasusRAG. Payload: {@code {"name":"simple-qa"}}; result: the
 * fields of {@code RagResponseDTO}.
 */
@ApplicationScoped
public class PegasusScenarioJobHandler implements JobHandler {

    public static final String NAME = "name";

    private static final int MAX_NAME = 100;

    private final PegasusRagPort pegasus;
    private final PegasusRagService service;

    @Inject
    public PegasusScenarioJobHandler(PegasusRagPort pegasus, PegasusRagService service) {
        this.pegasus = pegasus;
        this.service = service;
    }

    @Override
    public JobType type() {
        return JobType.RAG_SCENARIO;
    }

    @Override
    public ExecutionLane lane() {
        return ExecutionLane.PARALLEL;
    }

    @Override
    public void validate(Map<String, Object> payload) {
        service.requireInstalled();
        RagPayload.onlyKnown(payload, Set.of(NAME));
        RagPayload.text(payload, NAME, MAX_NAME);
    }

    @Override
    public JobResult execute(Map<String, Object> payload, JobContext context) {
        String name = RagPayload.text(payload, NAME, MAX_NAME);
        context.emit(JobEvent.of(Instant.now(), name, "STARTED", null));
        RagResult result = pegasus.runScenario(name, context);
        context.emit(JobEvent.of(Instant.now(), name, result.outcome().name(), null));
        return JobResult.success(RagPayload.toMap(result));
    }
}
