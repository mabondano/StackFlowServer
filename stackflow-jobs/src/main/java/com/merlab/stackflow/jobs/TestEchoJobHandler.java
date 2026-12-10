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
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobType;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * {@code TEST_ECHO} (D3.7): gives back the text it gets, so the whole job system can be tried without any engine. Only
 * with {@link ConfigKeys#JOBS_TEST_ECHO}{@code =true}.
 *
 * <p>Payload, all optional: {@code text} (default {@value #DEFAULT_TEXT}) and {@code seconds} (0 to 60, default 0), how
 * long it works. It reports every second and can be cancelled. Result: {@code {"echo":"<text>"}}.</p>
 */
@ApplicationScoped
public class TestEchoJobHandler implements JobHandler {

    static final String TEXT = "text";
    static final String SECONDS = "seconds";
    static final String DEFAULT_TEXT = "hello";
    static final int MAX_TEXT = 1000;
    static final int MAX_SECONDS = 60;

    /** How often it looks for a cancellation. */
    private static final int CHECKS_PER_SECOND = 10;

    private final ConfigProvider config;
    private final long second;

    @Inject
    public TestEchoJobHandler(ConfigProvider config) {
        this(config, 1000);
    }

    /** @param second its length in milliseconds, so the tests do not have to wait */
    TestEchoJobHandler(ConfigProvider config, long second) {
        this.config = config;
        this.second = second;
    }

    @Override
    public JobType type() {
        return JobType.TEST_ECHO;
    }

    @Override
    public boolean active() {
        return Boolean.parseBoolean(config.get(ConfigKeys.JOBS_TEST_ECHO).trim());
    }

    @Override
    public ExecutionLane lane() {
        return ExecutionLane.PARALLEL;
    }

    @Override
    public void validate(Map<String, Object> payload) {
        List<ErrorDetail> wrong = new ArrayList<>();
        payload.forEach((name, value) -> {
            switch (name) {
                case TEXT -> {
                    if (value != null && !(value instanceof String text && text.length() <= MAX_TEXT)) {
                        wrong.add(new ErrorDetail("payload.text", "must be a text of at most " + MAX_TEXT + " characters"));
                    }
                }
                case SECONDS -> {
                    if (value != null && !(value instanceof Integer number && number >= 0 && number <= MAX_SECONDS)) {
                        wrong.add(new ErrorDetail("payload.seconds", "must be a whole number from 0 to " + MAX_SECONDS));
                    }
                }
                default -> wrong.add(new ErrorDetail("payload." + name, "unknown field"));
            }
        });
        if (!wrong.isEmpty()) {
            throw new ValidationFailedException("Request is invalid", wrong);
        }
    }

    @Override
    public JobResult execute(Map<String, Object> payload, JobContext context) throws InterruptedException {
        String text = payload.get(TEXT) instanceof String given ? given : DEFAULT_TEXT;
        int seconds = payload.get(SECONDS) instanceof Integer given ? given : 0;
        context.emit(JobEvent.of(Instant.now(), "echo", "STARTED", null));
        for (int done = 1; done <= seconds; done++) {
            for (int check = 0; check < CHECKS_PER_SECOND; check++) {
                if (context.isCancellationRequested()) {
                    return JobResult.success(null); // not stored: the job ends as CANCELLED
                }
                Thread.sleep(second / CHECKS_PER_SECOND);
            }
            context.emit(JobEvent.of(Instant.now(), "echo", "RUNNING", done + " of " + seconds + " seconds"));
        }
        context.emit(JobEvent.of(Instant.now(), "echo", "COMPLETED", null));
        return JobResult.success(Map.of("echo", text));
    }
}
