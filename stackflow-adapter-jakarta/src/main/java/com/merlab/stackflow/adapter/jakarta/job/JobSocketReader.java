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
package com.merlab.stackflow.adapter.jakarta.job;

import com.merlab.stackflow.adapter.jakarta.auth.SocketUsers;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.job.JobEventsDTO;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.jobs.JobQueueService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.control.ActivateRequestContext;
import jakarta.inject.Inject;

/**
 * Database access for {@link JobSocketEndpoint} (D5.1). Its threads belong to no HTTP request, so every call gets a
 * request context of its own.
 */
@ApplicationScoped
@ActivateRequestContext
public class JobSocketReader {

    private final SocketUsers users;
    private final JobQueueService jobs;

    @Inject
    public JobSocketReader(SocketUsers users, JobQueueService jobs) {
        this.users = users;
        this.jobs = jobs;
    }

    /**
     * Checks the user as {@code GET /jobs/{jobId}/events} does. The roles are the ones stored now.
     *
     * @return whether the user is an ADMIN
     * @throws com.merlab.stackflow.domain.error.UnauthorizedException if the user does not exist (any more)
     * @throws com.merlab.stackflow.domain.error.ForbiddenException    without the role VIEWER
     */
    public boolean isAdmin(String username) {
        return users.isAdmin(username, Roles.VIEWER);
    }

    /** The state first: if it is final, the events read afterwards are complete. */
    public JobEventsDTO read(String username, boolean admin, JobId id, long after) {
        Job job = jobs.get(username, admin, id);
        return JobMapper.toEventsDTO(job, after, jobs.events(username, admin, id, after));
    }
}
