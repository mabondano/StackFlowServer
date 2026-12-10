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

import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobId;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * {@link JobContext} of one running job (D3.1). Pure Java (R8): where the events go is decided by whoever creates it.
 *
 * <p>The handler and the request that cancels the job use it from different threads.</p>
 */
public final class DefaultJobContext implements JobContext {

    private final JobId jobId;
    private final String correlationId;
    private final Consumer<JobEvent> events;
    private final AtomicBoolean cancelRequested = new AtomicBoolean();
    private final AtomicBoolean cancelSeen = new AtomicBoolean();

    /**
     * @param jobId         the running job
     * @param correlationId of the request that created the job; may be {@code null}
     * @param events        receives every event, for example to store it
     */
    public DefaultJobContext(JobId jobId, String correlationId, Consumer<JobEvent> events) {
        this.jobId = Objects.requireNonNull(jobId, "jobId");
        this.correlationId = correlationId;
        this.events = Objects.requireNonNull(events, "events");
    }

    @Override
    public JobId jobId() {
        return jobId;
    }

    @Override
    public String correlationId() {
        return correlationId;
    }

    @Override
    public void emit(JobEvent event) {
        events.accept(Objects.requireNonNull(event, "event"));
    }

    @Override
    public boolean isCancellationRequested() {
        boolean requested = cancelRequested.get();
        if (requested) {
            cancelSeen.set(true);
        }
        return requested;
    }

    /**
     * {@code true} if the handler has been told to stop. Work that never asked has run to its end, so its result counts
     * although somebody wanted to cancel it (DISENO_CLASES_REST §4.1).
     */
    boolean cancellationSeen() {
        return cancelSeen.get();
    }

    /** Asks the handler to stop; it notices at its next check. Asking again changes nothing. */
    public void requestCancel() {
        cancelRequested.set(true);
    }
}
