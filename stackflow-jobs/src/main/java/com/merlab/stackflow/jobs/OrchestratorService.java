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
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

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
    default JobId scheduleJob(JobType type, Map<String, Object> payload, String correlationId, String user) {
        return startJob(type, payload, correlationId, user).id();
    }

    /** Like {@link #scheduleJob}, for a caller that wants to wait for the end (E4.3). */
    StartedJob startJob(JobType type, Map<String, Object> payload, String correlationId, String user);

    /**
     * Like {@link #scheduleJob}, for something that happened and not for somebody who waits (I3.3): the caller goes on in
     * any case.
     *
     * @param cause what happened, such as {@code alert-77}; the job carries it as its correlation id
     * @param check runs first; if it throws, there is no job. {@code null} for none
     */
    Triggered triggerEvent(String cause, JobType type, Map<String, Object> payload, String user, Runnable check);

    /**
     * What {@link #triggerEvent} did.
     *
     * @param job   {@code null} if there is none
     * @param error why there is none, for people; otherwise {@code null}
     */
    record Triggered(JobId job, String error) {
    }

    /**
     * A job that runs in the background.
     *
     * @param end what comes out of it, as soon as it is stored; no result if the job is cancelled
     */
    record StartedJob(JobId id, Future<JobResult> end) {

        /** Waits for the result; empty if the job needs longer or is cancelled. The job goes on in any case. */
        public Optional<JobResult> await(Duration atMost) {
            try {
                return Optional.of(end.get(atMost.toMillis(), TimeUnit.MILLISECONDS));
            } catch (TimeoutException | CancellationException | ExecutionException e) {
                return Optional.empty(); // the state of the job tells more
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return Optional.empty();
            }
        }
    }

    /**
     * Cancels a job. A waiting one never starts; a running one becomes {@code CANCELLING} and stops at its next check, or
     * runs to its end if it never checks. Cancelling twice changes nothing.
     *
     * @return {@code false} if the job is already {@code COMPLETED} or {@code FAILED}
     * @throws com.merlab.stackflow.domain.error.NotFoundException if the job does not exist
     */
    boolean cancel(JobId id);
}
