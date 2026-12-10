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

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.storage.dao.JobQueueDao;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.transaction.Transactional.TxType;
import java.time.Instant;
import java.util.concurrent.CancellationException;
import java.util.function.Consumer;

/**
 * Stores what happens to a running job (D3.2). Each method is one short transaction of its own, so everybody sees the
 * progress at once, and it stays if the work of the handler is rolled back. Whoever follows the job hears of every change
 * through the {@link JobEventBus} (D5.1).
 */
@ApplicationScoped
@Transactional(TxType.REQUIRES_NEW)
public class JobLifecycleBean {

    private final JobQueueDao jobs;
    private final Consumer<Object> events;

    @Inject
    public JobLifecycleBean(JobQueueDao jobs, Event<Object> events) {
        this(jobs, (Consumer<Object>) events::fire);
    }

    /** @param events receives every {@link JobChanged} and {@link JobFinishedEvent} */
    JobLifecycleBean(JobQueueDao jobs, Consumer<Object> events) {
        this.jobs = jobs;
        this.events = events;
    }

    /** Stores a new job; after this call every thread sees it. */
    public void create(Job job) {
        jobs.save(job);
    }

    public Job get(JobId id) {
        return jobs.find(id).orElseThrow(() -> new NotFoundException("Job not found: " + id));
    }

    /**
     * {@code PENDING} → {@code RUNNING}. Only one thread can do it.
     *
     * @throws CancellationException if the job was cancelled while it was waiting
     */
    public Job start(JobId id) {
        boolean started = jobs.updateStatus(id, JobStatus.RUNNING, Instant.now());
        Job job = get(id);
        if (started) {
            changed(id);
            return job;
        }
        if (job.status() == JobStatus.CANCELLED) {
            throw new CancellationException("Job " + id + " was cancelled before it started");
        }
        throw new ConflictException("Job " + id + " is " + job.status() + " and cannot start");
    }

    /**
     * {@code PENDING} → {@code CANCELLED}, {@code RUNNING} → {@code CANCELLING}; in any other state nothing changes.
     *
     * @return the state afterwards
     */
    public JobStatus cancel(JobId id) {
        // this first call locks the job until the end of the transaction, so it cannot start or finish in between
        if (jobs.updateStatus(id, JobStatus.CANCELLING, Instant.now())) {
            changed(id);
            return JobStatus.CANCELLING;
        }
        JobStatus status = get(id).status();
        if (status == JobStatus.PENDING) {
            change(id, JobStatus.CANCELLED);
            return JobStatus.CANCELLED;
        }
        return status;
    }

    /** {@code true} if somebody has asked to cancel the running job. */
    public boolean isCancelling(JobId id) {
        return jobs.find(id).filter(job -> job.status() == JobStatus.CANCELLING).isPresent();
    }

    public void event(JobId id, JobEvent event) {
        jobs.appendEvent(id, event);
        changed(id);
    }

    /** Result and final state together: {@code COMPLETED} or {@code FAILED}. */
    public void finish(JobId id, JobResult result) {
        jobs.saveResult(id, result);
        change(id, result.success() ? JobStatus.COMPLETED : JobStatus.FAILED);
    }

    /** {@code CANCELLING} → {@code CANCELLED}; a cancelled job has no result. */
    public void cancelled(JobId id) {
        change(id, JobStatus.CANCELLED);
    }

    /** @param target a final state */
    private void change(JobId id, JobStatus target) {
        if (!jobs.updateStatus(id, target, Instant.now())) {
            throw new ConflictException("Job " + id + " cannot become " + target);
        }
        changed(id);
        events.accept(new JobFinishedEvent(id, target));
    }

    private void changed(JobId id) {
        events.accept(new JobChanged(id));
    }
}
