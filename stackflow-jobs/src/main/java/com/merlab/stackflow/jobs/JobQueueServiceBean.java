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

import com.merlab.stackflow.domain.error.JobNotFinishedException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobQuery;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.storage.dao.JobQueueDao;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Optional;

/** {@link JobQueueService}. */
@ApplicationScoped
public class JobQueueServiceBean implements JobQueueService {

    private final JobQueueDao jobs;

    @Inject
    public JobQueueServiceBean(JobQueueDao jobs) {
        this.jobs = jobs;
    }

    @Override
    public Job get(String username, boolean admin, JobId id) {
        return jobs.find(id)
                .filter(job -> admin || username != null && username.equals(job.createdBy()))
                .orElseThrow(() -> new NotFoundException("Job not found: " + id));
    }

    @Override
    public List<Job> list(String username, boolean admin, JobQuery query) {
        return jobs.list(allowed(username, admin, query));
    }

    @Override
    public long count(String username, boolean admin, JobQuery query) {
        return jobs.count(allowed(username, admin, query));
    }

    @Override
    public List<JobEvent> events(String username, boolean admin, JobId id, long after) {
        get(username, admin, id);
        return jobs.events(id, after);
    }

    @Override
    public Optional<JobResult> result(String username, boolean admin, JobId id) {
        Job job = get(username, admin, id);
        if (!job.status().isFinal()) {
            throw new JobNotFinishedException("Job " + id + " is " + job.status() + " and has no result yet");
        }
        return jobs.result(id);
    }

    /** A query without user would find the jobs of everybody, so a missing name must never get through. */
    private static JobQuery allowed(String username, boolean admin, JobQuery query) {
        if (admin) {
            return query;
        }
        if (username == null) {
            throw new UnauthorizedException("Missing, invalid or expired token");
        }
        return new JobQuery(query.type(), query.status(), username, query.correlationId(), query.offset(),
                query.limit());
    }
}
