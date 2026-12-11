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

import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.storage.dao.UserDao;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.Map;

/** {@link OrchestratorService}. Every change is committed before the worker hears of it. */
@ApplicationScoped
public class OrchestratorServiceBean implements OrchestratorService {

    private final WorkerService worker;
    private final JobLifecycleBean lifecycle;
    private final UserDao users;

    @Inject
    public OrchestratorServiceBean(WorkerService worker, JobLifecycleBean lifecycle, UserDao users) {
        this.worker = worker;
        this.lifecycle = lifecycle;
        this.users = users;
    }

    @Override
    public StartedJob startJob(JobType type, Map<String, Object> payload, String correlationId, String user) {
        if (user != null && users.findByUsername(user) == null) {
            throw new UnauthorizedException("Missing, invalid or expired token"); // deleted after the login
        }
        Job job = Job.create(type, payload, correlationId, user, Instant.now());
        worker.validate(type, job.payload());
        lifecycle.create(job);
        return new StartedJob(job.id(), worker.execute(job.id()));
    }

    @Override
    public boolean cancel(JobId id) {
        JobStatus status = lifecycle.cancel(id);
        if (status == JobStatus.CANCELLING) {
            worker.requestCancel(id);
        }
        return status == JobStatus.CANCELLING || status == JobStatus.CANCELLED;
    }
}
