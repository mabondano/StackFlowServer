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
package com.merlab.stackflow.rpn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.config.ConfigProvider;
import java.time.Duration;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class StackLimitsBeanTest {

    private static final Logger LOG = Logger.getLogger(StackLimitsBean.class.getName());

    private final ConfigProvider config = mock(ConfigProvider.class);
    private final StackLimitsBean limits = new StackLimitsBean(config);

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
    void theDefaults() {
        assertEquals(Duration.ofMinutes(30), limits.sessionTtl());
        assertEquals(10, limits.sessionsPerUser());
        assertEquals(256, limits.maxDepth());
    }

    @Test
    void theSettings() {
        when(config.find(ConfigKeys.STACK_SESSION_TTL)).thenReturn(Optional.of(" PT2H "));
        when(config.find(ConfigKeys.STACK_SESSIONS_PER_USER)).thenReturn(Optional.of("3"));
        when(config.find(ConfigKeys.STACK_MAX_DEPTH)).thenReturn(Optional.of("10000"));
        assertEquals(Duration.ofHours(2), limits.sessionTtl());
        assertEquals(3, limits.sessionsPerUser());
        assertEquals(10_000, limits.maxDepth());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "0", "-1", "many", "PT0S", "P9D", "99999999999"})
    void aWrongValueIsTheDefault(String value) {
        when(config.find(any())).thenReturn(Optional.of(value));
        assertEquals(Duration.ofMinutes(30), limits.sessionTtl());
        assertEquals(10, limits.sessionsPerUser());
        assertEquals(256, limits.maxDepth());
    }
}
