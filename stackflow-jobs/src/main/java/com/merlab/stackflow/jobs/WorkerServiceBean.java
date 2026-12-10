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

import com.merlab.stackflow.domain.error.CapabilityNotSupportedException;
import com.merlab.stackflow.domain.error.ErrorCode;
import com.merlab.stackflow.domain.error.StackflowException;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobType;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.eclipse.microprofile.context.ManagedExecutor;
import org.eclipse.microprofile.context.ThreadContext;
import org.slf4j.MDC;

/** {@link WorkerService}: takes the handler of the type and looks after states, events, result and errors (D3.2). */
@ApplicationScoped
public class WorkerServiceBean implements WorkerService {

    private static final Logger LOG = Logger.getLogger(WorkerServiceBean.class.getName());

    /** The same key as in the {@code CorrelationIdFilter}, so request and job are found together in the log. */
    private static final String MDC_KEY = "correlationId";

    /** The client sees no internals of an unexpected error; the log has them. */
    static final String INTERNAL_ERROR_MESSAGE =
            "Unexpected error. Quote the correlationId of the job to find the cause in the server log.";

    private final Map<JobType, JobHandler> handlers = new EnumMap<>(JobType.class);
    private final JobLifecycleBean lifecycle;
    private final Executor parallel;
    private final Executor serial;
    private final Map<JobId, DefaultJobContext> running = new ConcurrentHashMap<>();

    @Inject
    public WorkerServiceBean(@Any Instance<JobHandler> handlers, JobLifecycleBean lifecycle,
            SerialExecutionBean serial) {
        this(handlers, lifecycle, ownThreads(), serial::execute);
    }

    WorkerServiceBean(Iterable<JobHandler> handlers, JobLifecycleBean lifecycle, Executor parallel,
            Executor serial) {
        for (JobHandler handler : handlers) {
            JobHandler other = this.handlers.put(handler.type(), handler);
            if (other != null) {
                throw new IllegalStateException("Two handlers for " + handler.type() + ": " + other.getClass().getName()
                        + " and " + handler.getClass().getName());
            }
        }
        this.lifecycle = lifecycle;
        this.parallel = parallel;
        this.serial = serial;
    }

    /**
     * Threads of the server that take nothing from the request: its transaction and its user end long before the job.
     */
    private static Executor ownThreads() {
        return ManagedExecutor.builder().propagated().cleared(ThreadContext.ALL_REMAINING).build();
    }

    @Override
    public void validate(JobType type, Map<String, Object> payload) {
        handler(type).validate(payload);
    }

    private JobHandler handler(JobType type) {
        JobHandler handler = handlers.get(type);
        if (handler == null) {
            throw new CapabilityNotSupportedException("This server cannot run jobs of type " + type);
        }
        return handler;
    }

    @Override
    public CompletableFuture<JobResult> execute(JobId id) {
        CompletableFuture<JobResult> future = new CompletableFuture<>();
        try {
            lane(lifecycle.get(id).type()).execute(() -> {
                try {
                    future.complete(run(id));
                } catch (Throwable e) {
                    notRun(id, e, future);
                }
            });
        } catch (RuntimeException e) {
            notRun(id, e, future);
        }
        return future;
    }

    /** Without a handler the lane does not matter: {@link #work} ends the job with an error. */
    private Executor lane(JobType type) {
        JobHandler handler = handlers.get(type);
        return handler != null && handler.lane() == ExecutionLane.SERIAL ? serial : parallel;
    }

    private static void notRun(JobId id, Throwable error, CompletableFuture<JobResult> future) {
        if (!(error instanceof CancellationException)) {
            LOG.log(Level.SEVERE, "Job " + id + " could not be run or its end could not be stored", error);
        }
        future.completeExceptionally(error);
    }

    @Override
    public boolean requestCancel(JobId id) {
        DefaultJobContext context = running.get(id);
        if (context == null) {
            return false;
        }
        context.requestCancel();
        return true;
    }

    private JobResult run(JobId id) {
        Job job = lifecycle.start(id);
        DefaultJobContext context =
                new DefaultJobContext(id, job.correlationId(), event -> lifecycle.event(id, event));
        running.put(id, context);
        if (job.correlationId() != null) {
            MDC.put(MDC_KEY, job.correlationId());
        }
        try {
            // a cancellation between start() and put() has found no running job
            if (lifecycle.isCancelling(id)) {
                context.requestCancel();
            }
            JobResult result = work(job, context);
            if (context.cancellationSeen()) {
                lifecycle.cancelled(id);
                throw new CancellationException("Job " + id + " was cancelled");
            }
            return store(job, result);
        } finally {
            running.remove(id);
            MDC.remove(MDC_KEY);
        }
    }

    /** The result of the handler; every problem becomes a failure, so no job stays {@code RUNNING}. */
    private JobResult work(Job job, DefaultJobContext context) {
        try {
            return Objects.requireNonNull(handler(job.type()).execute(job.payload(), context),
                    "The handler returned no result");
        } catch (StackflowException e) {
            return JobResult.failure(e.code().name(), e.getMessage());
        } catch (Throwable e) {
            return context.cancellationSeen() ? null : unexpected(job, e);
        }
    }

    /** A value that cannot be stored, for example because it is no JSON, is a failure of the job, too. */
    private JobResult store(Job job, JobResult result) {
        try {
            lifecycle.finish(job.id(), result);
            return result;
        } catch (RuntimeException e) {
            JobResult failure = unexpected(job, e);
            lifecycle.finish(job.id(), failure);
            return failure;
        }
    }

    private static JobResult unexpected(Job job, Throwable error) {
        LOG.log(Level.SEVERE, "Unexpected error in " + job + " (correlationId=" + job.correlationId() + ")", error);
        return JobResult.failure(ErrorCode.INTERNAL_ERROR.name(), INTERNAL_ERROR_MESSAGE);
    }
}
