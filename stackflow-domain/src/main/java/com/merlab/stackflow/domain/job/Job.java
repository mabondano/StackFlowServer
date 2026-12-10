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
package com.merlab.stackflow.domain.job;

import com.merlab.stackflow.domain.error.ConflictException;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Work that runs in the background (D1.2, DISENO_CLASES_REST §3.4). Immutable: a change gives a new {@code Job}, so
 * several threads may read one safely.
 *
 * @param id            id of the job
 * @param type          kind of work
 * @param status        current state; changes only with {@link #transitionTo}
 * @param payload       input of the work, its shape depends on the type; never {@code null}
 * @param engineRunId   id of the run inside the engine, if it has one
 * @param correlationId {@code X-Correlation-Id} of the request that created the job; may be {@code null}
 * @param createdBy     user name; {@code null} if the server created it or the user was deleted since
 * @param createdAt     when it was created
 * @param startedAt     when a handler started it; {@code null} until then
 * @param finishedAt    when it reached a final state; {@code null} until then
 */
public record Job(JobId id, JobType type, JobStatus status, Map<String, Object> payload, String engineRunId,
        String correlationId, String createdBy, Instant createdAt, Instant startedAt, Instant finishedAt) {

    public Job {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        // not Map.copyOf: a JSON object may contain null values
        payload = payload == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(payload));
    }

    /** A new job with a new id, waiting for a thread. */
    public static Job create(JobType type, Map<String, Object> payload, String correlationId, String createdBy,
            Instant now) {
        return new Job(JobId.create(), type, JobStatus.PENDING, payload, null, correlationId, createdBy, now, null,
                null);
    }

    /**
     * The job in its next state. {@code RUNNING} sets {@code startedAt}, a final state sets {@code finishedAt}.
     *
     * @throws ConflictException (409) if the table of {@link JobStatus} does not allow the change
     */
    public Job transitionTo(JobStatus target, Instant now) {
        if (!status.canTransitionTo(target)) {
            throw new ConflictException("Job " + id + " is " + status + " and cannot become " + target);
        }
        return new Job(id, type, target, payload, engineRunId, correlationId, createdBy, createdAt,
                target == JobStatus.RUNNING ? now : startedAt, target.isFinal() ? now : finishedAt);
    }

    /** The job with the id of its run inside the engine. */
    public Job withEngineRunId(String runId) {
        return new Job(id, type, status, payload, runId, correlationId, createdBy, createdAt, startedAt, finishedAt);
    }

    /** Without the payload, which may be large or private, so a job can be logged. */
    @Override
    public String toString() {
        return "Job[id=" + id + ", type=" + type + ", status=" + status + "]";
    }
}
