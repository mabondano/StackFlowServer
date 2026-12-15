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

import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.jobs.ExecutionLane;
import com.merlab.stackflow.jobs.JobHandler;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/** Handler of the serial lane for {@link WorkerTest}: tells how many of its jobs run at the same time. */
@ApplicationScoped
public class SerialCheckHandler implements JobHandler {

    private final AtomicInteger running = new AtomicInteger();

    @Override
    public JobType type() {
        return JobType.RAG_INDEXING; // has no handler of its own before group J
    }

    @Override
    public ExecutionLane lane() {
        return ExecutionLane.SERIAL;
    }

    @Override
    public JobResult execute(Map<String, Object> payload, JobContext context) throws Exception {
        int atOnce = running.incrementAndGet();
        try {
            Thread.sleep(100);
            return JobResult.success(Map.of("atOnce", atOnce, "thread", Thread.currentThread().getName(),
                    "classLoader", Thread.currentThread().getContextClassLoader() == getClass().getClassLoader()));
        } finally {
            running.decrementAndGet();
        }
    }
}
