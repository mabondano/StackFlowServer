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
package com.merlab.stackflow.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.config.ConfigProvider;
import com.merlab.stackflow.domain.error.UnprocessableResultException;
import com.merlab.stackflow.ports.MemoryBudget;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** F2.3: one load and all loads together stay below stackflow.data.maxLoadBytes. */
class ResourceManagerBeanTest {

    private final ResourceManagerBean budget = new ResourceManagerBean(new ConfigProvider() {
        @Override
        public Optional<String> find(String key) {
            return Optional.of(get(key));
        }

        @Override
        public String get(String key) {
            return ConfigKeys.DATA_MAX_LOAD_BYTES.equals(key) ? "100" : null;
        }
    });

    @Test
    void oneLoadTooLargeSaysToReadPages() {
        UnprocessableResultException ex = assertThrows(UnprocessableResultException.class,
                () -> budget.reserve(101, "signal:7"));
        assertTrue(ex.getMessage().startsWith("signal:7 is too large to load whole: 101 bytes, at most 100"),
                ex.getMessage());
        assertEquals(0, budget.inUse());
    }

    @Test
    void theLoadsTogetherShareTheLimit() {
        try (MemoryBudget.Reservation first = budget.reserve(60, "signal:1")) {
            assertEquals(60, budget.inUse());
            assertThrows(UnprocessableResultException.class, () -> budget.reserve(50, "signal:2"));
            assertEquals(60, budget.inUse());
            MemoryBudget.Reservation second = budget.reserve(40, "signal:3");
            second.close();
            second.close(); // twice gives back only once
            assertEquals(60, budget.inUse());
        }
        assertEquals(0, budget.inUse());
    }
}
