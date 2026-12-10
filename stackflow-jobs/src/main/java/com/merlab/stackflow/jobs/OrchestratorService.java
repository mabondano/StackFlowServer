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
import com.merlab.stackflow.domain.job.JobType;
import java.util.Map;

/**
 * The entrance for all background work (D3.4, DISENO_REVISION_3 §7): creates jobs and cancels them. Who may do it is
 * checked by the caller.
 */
public interface OrchestratorService {

    /**
     * Creates a job and lets it run in the background. It is stored at once, in a transaction of its own: it stays even if
     * the caller rolls back.
     *
     * @param payload       input, its shape depends on the type; {@code null} means empty
     * @param correlationId of the request; may be {@code null}
     * @param user          name of the user who wants it; may be {@code null} for the server itself
     * @throws com.merlab.stackflow.domain.error.StackflowException if the input is wrong or this server cannot run the
     *         type, or if the user does not exist (any more); then there is no job
     */
    JobId scheduleJob(JobType type, Map<String, Object> payload, String correlationId, String user);

    /**
     * Cancels a job. A waiting one never starts; a running one becomes {@code CANCELLING} and stops at its next check, or
     * runs to its end if it never checks. Cancelling twice changes nothing.
     *
     * @return {@code false} if the job is already {@code COMPLETED} or {@code FAILED}
     * @throws com.merlab.stackflow.domain.error.NotFoundException if the job does not exist
     */
    boolean cancel(JobId id);
}
