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
package com.merlab.stackflow.jobs;

import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobType;
import java.util.Map;

/**
 * Does the work of one {@link JobType} (D3.1). There is one handler per type; a new kind of work is a new handler, and
 * nothing else changes.
 *
 * <p>A handler only works: the worker changes the state of the job, stores the result and catches the errors (D3.2).</p>
 */
public interface JobHandler {

    /** The kind of work this handler does. */
    JobType type();

    /**
     * {@code false} switches the handler off, as if this server did not know the type. Asked once, at start.
     */
    default boolean active() {
        return true;
    }

    /** {@link ExecutionLane#SERIAL} if two of these jobs must never run at the same time. */
    ExecutionLane lane();

    /**
     * Checks the input before the job is created, so a mistake is answered at once (400) and gives no failed job. Quick
     * checks only: the caller waits.
     *
     * @param payload input of the job, never {@code null}
     * @throws com.merlab.stackflow.domain.error.StackflowException if the job cannot work with it, usually a
     *         {@code ValidationFailedException}; another one if the engine is missing
     */
    default void validate(Map<String, Object> payload) {
    }

    /**
     * Does the work, in its own thread and without a transaction.
     *
     * <p>Long work reports its progress with {@link JobContext#emit} and asks {@link JobContext#isCancellationRequested}
     * between its steps; if it is {@code true}, it stops and returns. What it returns then does not matter.</p>
     *
     * <p>The same sign comes when the time of the job is over. After {@code ENGINE_UNAVAILABLE} or
     * {@code UPSTREAM_TIMEOUT} the method may be called again for the same job (settings of {@link JobLimitsBean}).</p>
     *
     * @param payload input of the job, never {@code null}; its shape depends on the type
     * @param context the running job
     * @return the result, or {@link JobResult#failure} for an expected failure
     * @throws Exception any other problem; the job then ends as {@code FAILED}
     */
    JobResult execute(Map<String, Object> payload, JobContext context) throws Exception;
}
