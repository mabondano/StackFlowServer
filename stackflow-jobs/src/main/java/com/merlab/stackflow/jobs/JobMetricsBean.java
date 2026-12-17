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

import com.merlab.stackflow.domain.job.JobQuery;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.domain.monitor.MetricSource;
import com.merlab.stackflow.storage.dao.JobQueueDao;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.Map;

/** How many jobs wait, run and have failed (K1.2). */
@ApplicationScoped
public class JobMetricsBean implements MetricSource {

    private final JobQueueDao jobs;
    private final SerialExecutionBean serial;

    @Inject
    public JobMetricsBean(JobQueueDao jobs, SerialExecutionBean serial) {
        this.jobs = jobs;
        this.serial = serial;
    }

    @Override
    public Map<String, Double> metrics() {
        return Map.of("jobs.pending", count(JobStatus.PENDING), "jobs.running", count(JobStatus.RUNNING),
                "jobs.failed.total", count(JobStatus.FAILED), "jobs.serial.waiting", (double) serial.waiting());
    }

    private double count(JobStatus status) {
        return jobs.count(new JobQuery(null, status, null, 0, 1));
    }
}
