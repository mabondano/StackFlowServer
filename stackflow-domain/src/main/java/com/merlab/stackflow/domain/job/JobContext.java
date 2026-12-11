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
package com.merlab.stackflow.domain.job;

/** What a running handler or engine knows of its job (D1.2): it reports progress here and sees a cancellation. */
public interface JobContext {

    JobId jobId();

    /** {@code X-Correlation-Id} of the request that created the job, for the logs; may be {@code null}. */
    String correlationId();

    /** Who created the job; what it stores belongs to them. */
    String username();

    /** Reports progress. The sequence of the event is ignored; the server assigns it. */
    void emit(JobEvent event);

    /**
     * {@code true} once somebody asked to cancel the job. Long work asks this between its steps and stops; work that
     * never asks simply runs to its end.
     */
    boolean isCancellationRequested();
}
