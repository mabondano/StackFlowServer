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
package com.merlab.stackflow.host;

import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.jobs.ExecutionLane;
import com.merlab.stackflow.jobs.JobHandler;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Status;
import jakarta.transaction.TransactionSynchronizationRegistry;
import java.time.Instant;
import java.util.Map;
import org.slf4j.MDC;

/**
 * Handler for {@link WorkerTest}: tells what it sees in the thread of the job, or works until it is cancelled. It takes
 * the place of the real {@code TEST_ECHO}, which is switched off in tests.
 */
@ApplicationScoped
public class JobCheckHandler implements JobHandler {

    @Inject
    TransactionSynchronizationRegistry transactions;

    @Override
    public JobType type() {
        return JobType.TEST_ECHO;
    }

    @Override
    public ExecutionLane lane() {
        return ExecutionLane.PARALLEL;
    }

    @Override
    public void validate(Map<String, Object> payload) {
        if (payload.containsKey("wrong")) {
            throw new ValidationFailedException("wrong is not allowed");
        }
    }

    @Override
    public JobResult execute(Map<String, Object> payload, JobContext context) throws Exception {
        context.emit(JobEvent.of(Instant.now(), "check", "STARTED", null));
        while (payload.containsKey("endless") && !context.isCancellationRequested()) {
            Thread.sleep(20);
        }
        return JobResult.success(Map.of(
                "thread", Thread.currentThread().getName(),
                "transaction", transactions.getTransactionStatus() != Status.STATUS_NO_TRANSACTION,
                "correlationId", String.valueOf(MDC.get("correlationId")),
                "jobId", String.valueOf(MDC.get("jobId")),
                "classLoader", Thread.currentThread().getContextClassLoader() == getClass().getClassLoader()));
    }
}
