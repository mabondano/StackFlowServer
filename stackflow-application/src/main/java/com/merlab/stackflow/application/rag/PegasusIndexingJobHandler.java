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
import com.merlab.stackflow.domain.rag.RagIndexing;
import com.merlab.stackflow.jobs.ExecutionLane;
import com.merlab.stackflow.jobs.JobHandler;
import com.merlab.stackflow.ports.PegasusRagPort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * {@code RAG_INDEXING} (J1.4): indexes stored files as a new use case of PegasusRAG. Payload: the fields of
 * {@code RagIndexingDTO}; the result is what the engine says. One at a time: two could want the same id.
 */
@ApplicationScoped
public class PegasusIndexingJobHandler implements JobHandler {

    private static final String COLLECTION = "collection";
    private static final String FILE_IDS = "fileIds";
    private static final String REBUILD = "rebuild";
    private static final String OPTIONS = "options";
    private static final int MAX_NAME = 63;
    private static final int MAX_FILES = 500;

    /** Ids of use cases in PegasusRAG. */
    private static final String ID = "[a-z][a-z0-9]*(-[a-z0-9]+)*";
    private static final Map<String, String> OPTION_VALUES = Map.of("title", ".{0,240}", "target", "QDRANT|NEO4J|HYBRID",
            "exampleQuestion", "(?s).{0,1000}");

    private final PegasusRagPort pegasus;
    private final PegasusRagService service;

    @Inject
    public PegasusIndexingJobHandler(PegasusRagPort pegasus, PegasusRagService service) {
        this.pegasus = pegasus;
        this.service = service;
    }

    @Override
    public JobType type() {
        return JobType.RAG_INDEXING;
    }

    @Override
    public ExecutionLane lane() {
        return ExecutionLane.SERIAL;
    }

    @Override
    public void validate(Map<String, Object> payload) {
        service.requireInstalled();
        service.checkIndexing(toIndexing(payload));
    }

    private static RagIndexing toIndexing(Map<String, Object> payload) {
        RagPayload.onlyKnown(payload, Set.of(COLLECTION, FILE_IDS, REBUILD, OPTIONS));
        List<?> files = RagPayload.optional(payload, FILE_IDS, List.class, "a list");
        if (files == null || files.isEmpty() || files.size() > MAX_FILES || files.stream().anyMatch(Objects::isNull)) {
            throw RagPayload.invalid(FILE_IDS, "must have 1 to " + MAX_FILES + " ids of files");
        }
        @SuppressWarnings("unchecked") // JSON objects have texts as names
        Map<String, Object> options = RagPayload.optional(payload, OPTIONS, Map.class, "an object");
        String collection = RagPayload.text(payload, COLLECTION, MAX_NAME);
        if (!collection.matches(ID)) {
            throw RagPayload.invalid(COLLECTION, "must be small letters and digits, with - between words");
        }
        if (options != null) {
            options.forEach(PegasusIndexingJobHandler::checkOption);
        }
        return new RagIndexing(collection, files.stream().map(String::valueOf).toList(),
                Boolean.TRUE.equals(RagPayload.optional(payload, REBUILD, Boolean.class, "true or false")), options);
    }

    private static void checkOption(String name, Object value) {
        String allowed = OPTION_VALUES.get(name);
        if (allowed == null || !(value instanceof String text) || !text.matches(allowed)) {
            throw RagPayload.invalid(OPTIONS + "." + name,
                    "options are the texts title, exampleQuestion and target (QDRANT, NEO4J or HYBRID)");
        }
    }

    @Override
    public JobResult execute(Map<String, Object> payload, JobContext context) {
        RagIndexing indexing = toIndexing(payload);
        context.emit(JobEvent.of(Instant.now(), indexing.collection(), "STARTED", null));
        Map<String, Object> result = pegasus.index(indexing, service.checkIndexing(indexing), context);
        context.emit(JobEvent.of(Instant.now(), indexing.collection(), "COMPLETED", null));
        return JobResult.success(result);
    }
}
