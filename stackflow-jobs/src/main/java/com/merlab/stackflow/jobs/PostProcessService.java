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
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.domain.job.PostProcessTask;
import java.util.List;
import java.util.Map;

/** Follow-up jobs (D6.1, DISENO_REVISION_3 §7): when a job ends in a certain state, another one starts. */
public interface PostProcessService {

    /**
     * Attaches a follow-up to a job. If the job has already ended, the follow-up is decided at once, so it makes no
     * difference whether a quick job is still running. The follow-up job belongs to the owner of the parent job.
     *
     * @param username who asks
     * @param admin    an ADMIN may do it with every job, others only with their own
     * @param payload  input of the follow-up job; {@code null} for none
     * @param onStatus final state of the parent that starts it
     * @throws com.merlab.stackflow.domain.error.NotFoundException                (404) unknown job, or of somebody else
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException        (400) the payload does not fit the type
     * @throws com.merlab.stackflow.domain.error.CapabilityNotSupportedException (409) nothing here runs this type
     */
    PostProcessTask add(String username, boolean admin, JobId parent, JobType jobType, Map<String, Object> payload,
            JobStatus onStatus);

    /**
     * The follow-ups of a job, in the order in which they were attached.
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException (404) unknown job, or of somebody else
     */
    List<PostProcessTask> list(String username, boolean admin, JobId parent);

    /** At start: decides the follow-ups of jobs that ended right before the last stop of the server. */
    void startLeftBehind();
}
