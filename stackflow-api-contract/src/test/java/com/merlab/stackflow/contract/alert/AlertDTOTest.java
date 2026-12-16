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
package com.merlab.stackflow.contract.alert;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violations;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link AlertRuleDTO}, the {@link NonNegativeRate} rule and {@link AlertDTO}. */
class AlertDTOTest {

    private static AlertDTO open() {
        return new AlertDTO(77L, 4L, "EURUSD volatility", 3L, 118L, "volatility", "GT", 0.002, 0.0031, "WARNING",
                "volatility 0.0031 > 0.002", "OPEN", "2026-12-05T12:00:00.150Z", null, null, null, null, null, null);
    }

    @Test
    void ruleReadsTheDocumentedJson() {
        AlertRuleDTO rule = new AlertRuleDTO(4L, "EURUSD volatility", 3L, "volatility", "GT", 0.002, "WARNING", 300,
                true, null, null, null);
        String json = "{\"id\":4,\"name\":\"EURUSD volatility\",\"streamId\":3,\"metric\":\"volatility\","
                + "\"condition\":\"GT\",\"threshold\":0.002,\"severity\":\"WARNING\",\"cooldownSeconds\":300,"
                + "\"enabled\":true}";
        assertEquals(rule, fromJson(json, AlertRuleDTO.class));
        assertEquals(json, toJson(rule));
        assertValid(rule);
        assertEquals(300, rule.cooldownSecondsOrDefault());
        assertTrue(rule.active());
    }

    @Test
    void requestUsesDefaultsAndServerMetricsHaveNoStream() {
        AlertRuleDTO request = AlertRuleDTO.forStream("drop", 3, "mean", "LT", -1.5, "CRITICAL");
        assertEquals(request, roundTrip(request, AlertRuleDTO.class));
        assertValid(request);
        assertEquals(AlertRuleDTO.DEFAULT_COOLDOWN_SECONDS, request.cooldownSecondsOrDefault());
        assertTrue(request.active());
        AlertRuleDTO server = new AlertRuleDTO(null, "queue", null, "jobs.pending", "GT", 100.0, "INFO", 0, false,
                null, null, null);
        assertValid(server);
        assertFalse(server.active());
    }

    @Test
    void rateThresholdMustNotBeNegative() {
        AlertRuleDTO rate = AlertRuleDTO.forStream("jump", 3, "mean", "RATE", -0.1, "WARNING");
        assertEquals(Set.of("threshold"), violatedFields(rate));
        assertEquals("a RATE threshold must not be negative", violations(rate).iterator().next().getMessage());
        assertValid(AlertRuleDTO.forStream("jump", 3, "mean", "RATE", 0.0, "WARNING"));
        assertValid(AlertRuleDTO.forStream("jump", 3, "mean", "RATE", 0.01, "WARNING"));
    }

    @Test
    void ruleFieldsAreChecked() {
        assertEquals(Set.of("id", "name", "streamId", "metric", "condition", "threshold", "severity",
                "cooldownSeconds"), violatedFields(new AlertRuleDTO(0L, "", 0L, " ", "EQ", null, "FATAL", -1, null,
                        null, null, null)));
        assertEquals(Set.of("cooldownSeconds"), violatedFields(new AlertRuleDTO(null, "r", 3L, "m", "GT", 1.0, "INFO",
                AlertRuleDTO.MAX_COOLDOWN_SECONDS + 1, null, null, null, null)));
    }

    @Test
    void alertReadsTheDocumentedJson() {
        String json = "{\"id\":77,\"ruleId\":4,\"ruleName\":\"EURUSD volatility\",\"streamId\":3,\"windowIndex\":118,"
                + "\"metric\":\"volatility\",\"condition\":\"GT\",\"threshold\":0.002,\"value\":0.0031,"
                + "\"severity\":\"WARNING\",\"message\":\"volatility 0.0031 > 0.002\",\"state\":\"OPEN\","
                + "\"triggeredAt\":\"2026-12-05T12:00:00.150Z\"}";
        assertEquals(open(), fromJson(json, AlertDTO.class));
        assertEquals(json, toJson(open()));
        assertValid(open());
        assertFalse(open().acknowledged());
    }

    @Test
    void acknowledgedAndServerAlerts() {
        AlertDTO acked = new AlertDTO(77L, 4L, "EURUSD volatility", 3L, 118L, "volatility", "GT", 0.002, 0.0031,
                "WARNING", null, "ACKNOWLEDGED", "2026-12-05T12:00:00.150Z", 1L, "2026-12-05T12:05:00Z", "BUY",
                "a1", "b2", "none");
        assertEquals(acked, roundTrip(acked, AlertDTO.class));
        assertValid(acked);
        assertTrue(acked.acknowledged());
        AlertDTO server = new AlertDTO(78L, 5L, "queue", null, null, "jobs.pending", "GT", 100.0, 140.0, "INFO",
                null, "OPEN", "2026-12-05T12:10:00Z", null, null, null, null, null, null);
        assertValid(server);
        assertEquals(Set.of("id", "ruleId", "ruleName", "windowIndex", "condition", "value", "severity", "state",
                "triggeredAt"), violatedFields(new AlertDTO(null, 0L, "", 3L, -1L, "m", "EQ", 1.0, null, "LOW", null,
                        "CLOSED", "", null, null, null, null, null, null)));
        assertEquals(Set.of("signal", "scenarioId", "useCaseId"), violatedFields(new AlertRuleDTO(null, "r", 3L, "m", "GT",
                1.0, "INFO", null, null, "HOLD", 0L, 0L)));
    }
}
