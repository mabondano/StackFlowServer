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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.config.ConfigProvider;
import com.merlab.stackflow.domain.job.JobType;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** {@link JobLimitsBean} (D3.5). */
class JobLimitsBeanTest {

    private static final Logger LOG = Logger.getLogger(JobLimitsBean.class.getName());

    private final ConfigProvider config = mock(ConfigProvider.class);
    private final JobLimitsBean limits = new JobLimitsBean(config);

    @BeforeEach
    void quiet() {
        LOG.setLevel(Level.OFF); // the wrong values below are on purpose
        when(config.find(any())).thenReturn(Optional.empty());
    }

    @AfterEach
    void logAgain() {
        LOG.setLevel(null);
    }

    @Test
    void withoutSettingsThereIsNoLimitAndNoRetry() {
        assertEquals(Optional.empty(), limits.timeout(JobType.ML_ALGORITHM));
        assertEquals(0, limits.retries(JobType.ML_ALGORITHM));
    }

    @Test
    void everyTypeHasItsOwnSettings() {
        when(config.find("stackflow.jobs.timeout.RAG_QUERY")).thenReturn(Optional.of(" PT10M "));
        when(config.find("stackflow.jobs.retries.RAG_QUERY")).thenReturn(Optional.of("3"));
        assertEquals(Optional.of(Duration.ofMinutes(10)), limits.timeout(JobType.RAG_QUERY));
        assertEquals(3, limits.retries(JobType.RAG_QUERY));
        assertEquals(Optional.empty(), limits.timeout(JobType.ML_ALGORITHM));
    }

    @ParameterizedTest
    @ValueSource(strings = {"10", "ten minutes", "PT0S", "-PT1M", "P300000000000D"})
    void aWrongTimeoutIsNoTimeout(String value) {
        when(config.find("stackflow.jobs.timeout.RAG_QUERY")).thenReturn(Optional.of(value));
        assertEquals(Optional.empty(), limits.timeout(JobType.RAG_QUERY));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "11", "two", "1.5"})
    void aWrongNumberIsNoRetry(String value) {
        when(config.find("stackflow.jobs.retries.RAG_QUERY")).thenReturn(Optional.of(value));
        assertEquals(0, limits.retries(JobType.RAG_QUERY));
    }

    @Test
    void thePausesGrowUpToOneMinute() {
        assertEquals(List.of(1L, 2L, 4L, 8L, 16L, 32L, 60L, 60L, 60L, 60L),
                IntStream.rangeClosed(1, 10).mapToObj(limits::pause).map(Duration::toSeconds).toList());
    }
}
