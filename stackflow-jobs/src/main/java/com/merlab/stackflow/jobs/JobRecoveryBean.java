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
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.storage.dao.JobQueueDao;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Looks after the jobs that the last stop of the server left behind (D3.6, DISENO_CLASES_REST §4.1). Called once at
 * start, before the first request.
 *
 * <p>Only one server may use the database: the jobs of a second one that is running would look left behind, too.</p>
 */
@ApplicationScoped
public class JobRecoveryBean {

    private static final Logger LOG = Logger.getLogger(JobRecoveryBean.class.getName());

    /** Code in the result; not an {@code ErrorCode}, because no request is ever answered with it. */
    static final String SERVER_RESTART = "SERVER_RESTART";

    private final JobQueueDao jobs;
    private final JobLifecycleBean lifecycle;
    private final WorkerService worker;

    @Inject
    public JobRecoveryBean(JobQueueDao jobs, JobLifecycleBean lifecycle, WorkerService worker) {
        this.jobs = jobs;
        this.lifecycle = lifecycle;
        this.worker = worker;
    }

    /**
     * Jobs that were running end as {@code FAILED}: nobody knows how far they got. Jobs that were still waiting have done
     * nothing yet, so they start now, the oldest first.
     *
     * <p>A problem here never keeps the server from starting; it is in the log.</p>
     */
    public void recoverOrphans() {
        try {
            List<Job> orphans = new ArrayList<>(jobs.findByStatus(JobStatus.RUNNING));
            orphans.addAll(jobs.findByStatus(JobStatus.CANCELLING));
            List<Job> waiting = jobs.findByStatus(JobStatus.PENDING);
            orphans.forEach(this::fail);
            waiting.forEach(job -> worker.execute(job.id()));
            if (!orphans.isEmpty() || !waiting.isEmpty()) {
                LOG.info("Jobs of the last run: " + orphans.size() + " ended as " + SERVER_RESTART + ", "
                        + waiting.size() + " waiting ones started");
            }
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "The jobs of the last run could not be recovered", e);
        }
    }

    private void fail(Job job) {
        try {
            lifecycle.finish(job.id(), JobResult.failure(SERVER_RESTART,
                    "The server was restarted while the job was running"));
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, job + " could not be ended after the restart", e);
        }
    }
}
