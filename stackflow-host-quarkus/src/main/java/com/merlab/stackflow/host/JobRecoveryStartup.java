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

import com.merlab.stackflow.application.ml.ModelService;
import com.merlab.stackflow.jobs.JobRecoveryBean;
import com.merlab.stackflow.jobs.PostProcessService;
import com.merlab.stackflow.jobs.ScheduleService;
import com.merlab.stackflow.pipeline.StreamProcessorService;
import com.merlab.stackflow.scenario.ScenarioRunCloser;
import io.quarkus.runtime.ShutdownEvent;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;

/**
 * At start, after Flyway and before the first request: looks after the jobs of the last run (D3.6) and their follow-ups
 * (D6.1), scenario runs (GSM6.1) and trainings (H2.2), sets the timers of the schedules (D6.3), and goes on with the streams (I1.3).
 */
@ApplicationScoped
public class JobRecoveryStartup {

    void onStart(@Observes StartupEvent event, JobRecoveryBean recovery, PostProcessService followUps,
            ScheduleService schedules, ScenarioRunCloser runs, StreamProcessorService streams, ModelService models) {
        recovery.recoverOrphans();
        runs.closeLeftBehind();
        models.closeLeftBehind();
        followUps.startLeftBehind();
        schedules.startTimers();
        streams.resume();
    }

    /** While the database is still there; otherwise the streams would fail (I1.3). */
    void onStop(@Observes ShutdownEvent event, StreamProcessorService streams) {
        streams.close();
    }
}
