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

import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.config.ConfigProvider;
import com.merlab.stackflow.domain.job.JobType;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.DateTimeException;
import java.time.Duration;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * How long a job may take and how often it is tried again (D3.5), from the settings {@link ConfigKeys#jobTimeout} and
 * {@link ConfigKeys#jobRetries}. They are read for every job, so a change counts from the next one on.
 *
 * <p>A wrong value does not stop the jobs: the log names it, and the default counts.</p>
 */
@ApplicationScoped
public class JobLimitsBean {

    private static final Logger LOG = Logger.getLogger(JobLimitsBean.class.getName());

    static final int MAX_RETRIES = 10;
    private static final Duration LONGEST_PAUSE = Duration.ofMinutes(1);

    private final ConfigProvider config;

    @Inject
    public JobLimitsBean(ConfigProvider config) {
        this.config = config;
    }

    /** The longest time from the start to the end of a job, with all its retries; empty if there is no limit. */
    public Optional<Duration> timeout(JobType type) {
        String key = ConfigKeys.jobTimeout(type.name());
        Optional<String> value = config.find(key);
        if (value.isEmpty()) {
            return Optional.empty();
        }
        try {
            Duration timeout = Duration.parse(value.get().trim());
            if (timeout.toMillis() > 0) {
                return Optional.of(timeout);
            }
        } catch (DateTimeException | ArithmeticException e) {
            // the same warning as for zero
        }
        LOG.warning(key + "=" + value.get() + " is not a duration such as PT10M; the job has no time limit");
        return Optional.empty();
    }

    /** How often a job is tried again after a temporary failure. */
    public int retries(JobType type) {
        String key = ConfigKeys.jobRetries(type.name());
        Optional<String> value = config.find(key);
        if (value.isEmpty()) {
            return 0;
        }
        try {
            int retries = Integer.parseInt(value.get().trim());
            if (retries >= 0 && retries <= MAX_RETRIES) {
                return retries;
            }
        } catch (NumberFormatException e) {
            // the same warning as for a number out of range
        }
        LOG.warning(key + "=" + value.get() + " is not a number from 0 to " + MAX_RETRIES + "; the job is tried once");
        return 0;
    }

    /** The pause before the next attempt: 1, 2, 4... seconds, at most one minute, so a busy engine can recover. */
    public Duration pause(int failedAttempts) {
        Duration pause = Duration.ofSeconds(1L << Math.min(failedAttempts - 1, 6));
        return pause.compareTo(LONGEST_PAUSE) > 0 ? LONGEST_PAUSE : pause;
    }
}
