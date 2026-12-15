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
package com.merlab.stackflow.scenario;

import com.merlab.stackflow.jobs.JobFinishedEvent;
import com.merlab.stackflow.jobs.WorkerServiceBean;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.TransactionPhase;
import jakarta.inject.Inject;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * No run stays {@code RUNNING} without its job (GSM6.1). It listens to the end of every job, and the server calls
 * {@link #closeLeftBehind} at its start.
 */
@ApplicationScoped
public class ScenarioRunCloser {

    private static final Logger LOG = Logger.getLogger(ScenarioRunCloser.class.getName());

    private final ScenarioRunService runs;
    private final Executor executor;

    @Inject
    public ScenarioRunCloser(ScenarioRunService runs) {
        this(runs, WorkerServiceBean.ownThreads());
    }

    ScenarioRunCloser(ScenarioRunService runs, Executor executor) {
        this.runs = runs;
        this.executor = executor;
    }

    /** In a thread of its own: the one that ends the job is still busy with the end of its transaction. */
    void onJobFinished(@Observes(during = TransactionPhase.AFTER_SUCCESS) JobFinishedEvent event) {
        executor.execute(() -> close(event.jobId().toString()));
    }

    /** For a server that stopped between the end of a job and the end of its runs. */
    public void closeLeftBehind() {
        close(null);
    }

    private void close(String jobId) {
        try {
            runs.closeLeftBehind(jobId);
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "The runs of " + (jobId == null ? "the last jobs" : "job " + jobId)
                    + " could not be closed", e);
        }
    }
}
