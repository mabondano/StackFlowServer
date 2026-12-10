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

import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobType;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Runs the jobs in background threads (D3.2, DISENO_REVISION_3 §7). */
public interface WorkerService {

    /**
     * Checks a job that is not created yet, with the handler of its type.
     *
     * @throws com.merlab.stackflow.domain.error.StackflowException if the input is wrong or this server cannot run the type
     */
    void validate(JobType type, Map<String, Object> payload);

    /**
     * Runs a stored job that is {@code PENDING} and returns at once. The job must already be committed, because another
     * thread reads it. Until its {@link ExecutionLane} has a free thread, it stays {@code PENDING}.
     *
     * <p>The end of the job is always stored; the future is for callers that want to wait for it.</p>
     *
     * @return the result, also for a job that failed. The future ends with a {@code CancellationException} if the job was
     *         cancelled, and with another exception if the job could not run: it does not exist, or it has already started
     */
    CompletableFuture<JobResult> execute(JobId id);

    /**
     * Tells a running job to stop; it does so at its next check. The state {@code CANCELLING} must already be stored.
     *
     * @return {@code false} if the job is not running here
     */
    boolean requestCancel(JobId id);
}
