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
import com.merlab.stackflow.storage.dao.PostProcessTaskDao;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.TransactionPhase;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;

/** {@link PostProcessService}. {@link PostProcessStarterBean} decides each task, so it happens only once. */
@ApplicationScoped
public class PostProcessServiceBean implements PostProcessService {

    private static final Logger LOG = Logger.getLogger(PostProcessServiceBean.class.getName());

    private final PostProcessTaskDao tasks;
    private final JobQueueService jobs;
    private final WorkerService worker;
    private final PostProcessStarterBean starter;
    private final Executor executor;

    @Inject
    public PostProcessServiceBean(PostProcessTaskDao tasks, JobQueueService jobs, WorkerService worker,
            PostProcessStarterBean starter) {
        this(tasks, jobs, worker, starter, WorkerServiceBean.ownThreads());
    }

    PostProcessServiceBean(PostProcessTaskDao tasks, JobQueueService jobs, WorkerService worker,
            PostProcessStarterBean starter, Executor executor) {
        this.tasks = tasks;
        this.jobs = jobs;
        this.worker = worker;
        this.starter = starter;
        this.executor = executor;
    }

    @Override
    public PostProcessTask add(String username, boolean admin, JobId parent, JobType jobType,
            Map<String, Object> payload, JobStatus onStatus) {
        jobs.get(username, admin, parent);
        Map<String, Object> input = payload == null ? Map.of() : payload;
        worker.validate(jobType, input);
        long id = tasks.save(parent, jobType, input, onStatus, Instant.now());
        // asked again: if the parent ended before the task was stored, nobody else starts it
        if (jobs.get(username, admin, parent).status().isFinal()) {
            starter.decide(id).ifPresent(worker::execute);
        }
        return tasks.find(id).orElseThrow();
    }

    @Override
    public List<PostProcessTask> list(String username, boolean admin, JobId parent) {
        jobs.get(username, admin, parent);
        return tasks.list(parent);
    }

    /** In a thread of its own: the one that ends the job is still busy with the end of its transaction. */
    void onJobFinished(@Observes(during = TransactionPhase.AFTER_SUCCESS) JobFinishedEvent event) {
        executor.execute(() -> {
            try {
                decide(tasks.list(event.jobId()));
            } catch (RuntimeException e) {
                LOG.log(Level.SEVERE, "The follow-ups of job " + event.jobId() + " could not be read", e);
            }
        });
    }

    @Override
    public void startLeftBehind() {
        try {
            decide(tasks.leftBehind());
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "The follow-ups of the last run could not be read", e);
        }
    }

    /** A problem with one task does not stop the others; it stays {@code WAITING} until the next start of the server. */
    private void decide(List<PostProcessTask> all) {
        for (PostProcessTask task : all) {
            try {
                starter.decide(task.id()).ifPresent(worker::execute);
            } catch (RuntimeException e) {
                LOG.log(Level.SEVERE, "Follow-up " + task.id() + " of job " + task.parent() + " could not be started", e);
            }
        }
    }
}
