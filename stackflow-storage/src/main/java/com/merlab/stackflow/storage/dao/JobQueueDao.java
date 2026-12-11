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
package com.merlab.stackflow.storage.dao;

import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobQuery;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * The stored jobs (D2.2, {@code JobRepository} in DISENO_CLASES_REST §3.7): tables {@code job_queue} and
 * {@code job_events}. It speaks the language of the domain; nobody else sees the entities. Times are stored in whole
 * seconds.
 *
 * <p>Methods that change a job throw {@link com.merlab.stackflow.domain.error.NotFoundException} if it does not exist.</p>
 */
public interface JobQueueDao {

    /** Stores a new job. */
    void save(Job job);

    Optional<Job> find(JobId id);

    /** One page of the matching jobs, the newest first. */
    List<Job> list(JobQuery query);

    /** Number of all matching jobs; offset and limit do not matter. */
    long count(JobQuery query);

    /** All jobs in this state, the oldest first. */
    List<Job> findByStatus(JobStatus status);

    /**
     * Changes the state, if the table of {@link JobStatus} allows it. The row is locked, so two changes at the same time
     * happen one after the other.
     *
     * @return {@code false} if the change is not allowed, for example because the job has finished in the meantime;
     *         nothing is changed then
     */
    boolean updateStatus(JobId id, JobStatus target, Instant now);

    /**
     * Stores a progress message with the next sequence of the job, without gaps or repetitions, also with several threads.
     * Texts longer than their column are cut: a long message must not stop the job.
     *
     * @return the sequence
     */
    long appendEvent(JobId id, JobEvent event);

    /** The events with a sequence greater than {@code after}, in order; {@code 0} gives all of them. */
    List<JobEvent> events(JobId id, long after);

    /**
     * Stores the result. Call it in the same transaction as the change to the final state.
     *
     * @throws IllegalArgumentException if the value cannot be written as JSON
     */
    void saveResult(JobId id, JobResult result);

    /**
     * The result of a job that is {@code COMPLETED} or {@code FAILED}; empty for any other state, also for
     * {@code CANCELLED}. The value comes back as plain JSON data: maps, lists, texts, numbers.
     */
    Optional<JobResult> result(JobId id);

    /** The jobs of a user stay without them. */
    void keepWithoutOwner(Long userId);
}
