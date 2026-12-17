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
package com.merlab.stackflow.pipeline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.stack.StackElement;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@link AlertRuleEvaluator} (I3.1). */
class AlertRuleEvaluatorTest {

    private static StreamResult result(StackElement... outputs) {
        return new StreamResult(1, 0, 0, 1, 1, List.of(outputs), Map.of("mean", 1.5, "broken", Double.NaN), null, null,
                null);
    }

    @Test
    void aRuleLooksAtAMetricOrAtTheOutput() {
        assertEquals(1.5, AlertRuleEvaluator.value("mean", result()));
        assertNull(AlertRuleEvaluator.value("other", result()));
        assertNull(AlertRuleEvaluator.value("broken", result()));
        assertEquals(3, AlertRuleEvaluator.value("output", result(StackElement.scalar(9), StackElement.scalar(3))));
        assertEquals(5, AlertRuleEvaluator.value("output", result(StackElement.vector(List.of(4.0, 5.0)))));
        assertNull(AlertRuleEvaluator.value("output", result(StackElement.text("no number"))));
        assertNull(AlertRuleEvaluator.value("output", result()));
        assertNull(AlertRuleEvaluator.value("output", null));
        assertNull(AlertRuleEvaluator.value("output", new StreamResult(1, 0, 0, 1, 1, null, null, "CONFLICT", "x", null)));
    }

    @Test
    void theThresholdItselfIsNotCrossed() {
        assertEquals(2.1, AlertRuleEvaluator.crossed("GT", 2, 2.1, null));
        assertNull(AlertRuleEvaluator.crossed("GT", 2, 2.0, null));
        assertEquals(1.9, AlertRuleEvaluator.crossed("LT", 2, 1.9, null));
        assertNull(AlertRuleEvaluator.crossed("LT", 2, 2.0, null));
        assertEquals(3, AlertRuleEvaluator.crossed("RATE", 2, 1.0, 4.0));
        assertNull(AlertRuleEvaluator.crossed("RATE", 3, 1.0, 4.0));
        assertNull(AlertRuleEvaluator.crossed("RATE", 0, 1.0, null), "the first window has nothing before it");
        assertNull(AlertRuleEvaluator.crossed("GT", 2, null, null));
        assertThrows(IllegalArgumentException.class, () -> AlertRuleEvaluator.crossed("EQ", 2, 2.0, null));
    }

    @Test
    void aCrossingIsSeenOnce() {
        assertEquals(1.0, AlertRuleEvaluator.crossed("CROSS_UP", 0, 1.0, -1.0));
        assertEquals(1.0, AlertRuleEvaluator.crossed("CROSS_UP", 0, 1.0, 0.0), "it rested on the threshold");
        assertNull(AlertRuleEvaluator.crossed("CROSS_UP", 0, 0.0, -1.0), "not above yet");
        assertNull(AlertRuleEvaluator.crossed("CROSS_UP", 0, 2.0, 1.0), "already above");
        assertNull(AlertRuleEvaluator.crossed("CROSS_UP", 0, -1.0, 1.0));
        assertEquals(-1.0, AlertRuleEvaluator.crossed("CROSS_DOWN", 0, -1.0, 1.0));
        assertNull(AlertRuleEvaluator.crossed("CROSS_DOWN", 0, -2.0, -1.0));
        assertNull(AlertRuleEvaluator.crossed("CROSS_DOWN", 0, -1.0, null), "the first window has nothing before it");
    }

    @Test
    void aRuleRestsAfterAnAlert() {
        Instant noon = Instant.parse("2026-12-16T12:00:00Z");
        assertFalse(AlertRuleEvaluator.resting(null, 60, noon));
        assertTrue(AlertRuleEvaluator.resting(noon, 60, noon.plusSeconds(59)));
        assertFalse(AlertRuleEvaluator.resting(noon, 60, noon.plusSeconds(60)));
        assertFalse(AlertRuleEvaluator.resting(noon, 0, noon));
    }

    @Test
    void theMessageIsForPeople() {
        assertEquals("output 1.1 > 1.0", AlertRuleEvaluator.message("output", "GT", 1, 1.1));
        assertEquals("output 0.9 < 1.0", AlertRuleEvaluator.message("output", "LT", 1, 0.9));
        assertEquals("mean changed by 3.0 > 2.0", AlertRuleEvaluator.message("mean", "RATE", 2, 3));
        assertEquals("output 0.1 crosses 0.0 upwards", AlertRuleEvaluator.message("output", "CROSS_UP", 0, 0.1));
        assertEquals("output -0.1 crosses 0.0 downwards", AlertRuleEvaluator.message("output", "CROSS_DOWN", 0, -0.1));
    }
}
