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

import com.merlab.stackflow.domain.error.StackflowException;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.PostProcessTask;
import com.merlab.stackflow.domain.job.PostProcessTask.State;
import com.merlab.stackflow.storage.dao.JobQueueDao;
import com.merlab.stackflow.storage.dao.PostProcessTaskDao;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.transaction.Transactional.TxType;
import java.time.Instant;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Decides one follow-up (D6.1). The end of the parent and the request that attaches the task may ask at the same moment:
 * the task is locked, so only the first one finds it waiting. The follow-up job is stored in the same transaction as the
 * decision, so even if the server stops, there is never a decision without its job or a second job.
 */
@ApplicationScoped
public class PostProcessStarterBean {

    private static final Logger LOG = Logger.getLogger(PostProcessStarterBean.class.getName());

    private final PostProcessTaskDao tasks;
    private final JobQueueDao jobs;
    private final WorkerService worker;

    @Inject
    public PostProcessStarterBean(PostProcessTaskDao tasks, JobQueueDao jobs, WorkerService worker) {
        this.tasks = tasks;
        this.jobs = jobs;
        this.worker = worker;
    }

    /**
     * To be called when the parent has ended. A task that is already decided stays as it is.
     *
     * @return the new job, which the caller must hand to the worker; if the server stops before, the next start does it
     */
    @Transactional(TxType.REQUIRES_NEW)
    public Optional<JobId> decide(long taskId) {
        PostProcessTask task = tasks.lockWaiting(taskId).orElse(null);
        if (task == null) {
            return Optional.empty();
        }
        Job parent = jobs.find(task.parent()).orElseThrow();
        if (parent.status() != task.onStatus() || !isPossible(task)) {
            tasks.finish(taskId, State.SKIPPED, null);
            return Optional.empty();
        }
        Job job = Job.create(task.jobType(), task.payload(), parent.correlationId(), parent.createdBy(), Instant.now());
        jobs.save(job);
        tasks.finish(taskId, State.STARTED, job.id());
        return Optional.of(job.id());
    }

    /** It was possible when the task was attached, but its type may have been switched off since. */
    private boolean isPossible(PostProcessTask task) {
        try {
            worker.validate(task.jobType(), task.payload());
            return true;
        } catch (StackflowException e) {
            LOG.warning("Follow-up " + task.id() + " of job " + task.parent() + " skipped: " + e.getMessage());
            return false;
        }
    }
}
