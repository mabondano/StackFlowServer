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

import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.domain.job.PostProcessTask;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Follow-up jobs, table {@code post_process_tasks} (D6.1). */
public interface PostProcessTaskDao {

    /**
     * Stores a new task in state {@code WAITING}.
     *
     * @param parent an existing job; the caller has checked it
     * @return its id
     */
    long save(JobId parent, JobType jobType, Map<String, Object> payload, JobStatus onStatus, Instant now);

    Optional<PostProcessTask> find(long id);

    /** All tasks of a job, in the order in which they were attached. */
    List<PostProcessTask> list(JobId parent);

    /**
     * The task, if it is still {@code WAITING}; nobody else gets it until the end of the transaction of the caller.
     */
    Optional<PostProcessTask> lockWaiting(long id);

    /** @param startedJobId the follow-up job; {@code null} for {@code SKIPPED} */
    void finish(long id, PostProcessTask.State state, JobId startedJobId);

    /** Tasks that still wait although their parent has ended, because the server was stopped in between. */
    List<PostProcessTask> leftBehind();
}
