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

import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobQuery;
import com.merlab.stackflow.domain.job.JobResult;
import java.util.List;
import java.util.Optional;

/**
 * Reads the jobs for a user (D4.1, DISENO_REVISION_3 §7). A user sees only their own jobs, an ADMIN sees all, also those
 * without owner. Every method that takes an id throws {@link com.merlab.stackflow.domain.error.NotFoundException} (404)
 * for a job of somebody else too, so nobody learns that it exists.
 *
 * <p>Whoever may see a job may cancel it: call {@link #get} and then {@link OrchestratorService#cancel}.</p>
 *
 * <p>{@code username} is the name of the logged-in user, {@code admin} whether they have the role ADMIN.</p>
 */
public interface JobQueueService {

    Job get(String username, boolean admin, JobId id);

    /** One page, the newest first. For others than an ADMIN, {@code createdBy} of the query is ignored. */
    List<Job> list(String username, boolean admin, JobQuery query);

    /** Number of all jobs that match the query of {@link #list}. */
    long count(String username, boolean admin, JobQuery query);

    /**
     * The events after this sequence, in order. To follow a job to its end, read its state with {@link #get} before: then
     * no event is missing once the state is final.
     */
    List<JobEvent> events(String username, boolean admin, JobId id, long after);

    /**
     * What came out of a finished job, or why it failed; empty if it was cancelled.
     *
     * @throws com.merlab.stackflow.domain.error.JobNotFinishedException (409) if it has not finished yet
     */
    Optional<JobResult> result(String username, boolean admin, JobId id);
}
