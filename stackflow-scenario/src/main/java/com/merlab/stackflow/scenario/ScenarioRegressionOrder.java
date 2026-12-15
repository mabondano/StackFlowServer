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

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Which scenarios to run and compare with their reference (GSM7.2): the payload of a {@code SCENARIO_REGRESSION} job.
 *
 * @param scenarioIds empty for all with a reference, at the moment when the job runs
 * @param tolerance   numbers that are not further apart are equal
 */
public record ScenarioRegressionOrder(List<Long> scenarioIds, Revision revision, double tolerance) {

    private static final String SCENARIO_IDS = "scenarioIds";
    private static final String TOLERANCE = "tolerance";

    public ScenarioRegressionOrder {
        scenarioIds = List.copyOf(scenarioIds);
    }

    /** @throws ValidationFailedException (400) if a field is wrong; the detail names it */
    public static ScenarioRegressionOrder of(Map<String, Object> payload) {
        Map<String, Object> runs = new LinkedHashMap<>(payload);
        Object tolerance = runs.remove(TOLERANCE);
        boolean all = runs.get(SCENARIO_IDS) == null;
        if (all) {
            runs.put(SCENARIO_IDS, List.of(1)); // only to check the rest
        }
        ScenarioRunOrder order = ScenarioRunOrder.of(runs);
        return new ScenarioRegressionOrder(all ? List.of() : order.scenarioIds(), order.revision(), number(tolerance));
    }

    private static double number(Object value) {
        if (value == null) {
            return Comparison.DEFAULT_TOLERANCE;
        }
        if (value instanceof Number number && number.doubleValue() >= 0 && Double.isFinite(number.doubleValue())) {
            return number.doubleValue();
        }
        throw new ValidationFailedException("Request is invalid",
                List.of(new ErrorDetail(TOLERANCE, "must be a number from 0")));
    }

    public Map<String, Object> toPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        if (!scenarioIds.isEmpty()) {
            payload.put(SCENARIO_IDS, scenarioIds);
        }
        payload.put("revision", revision.name());
        payload.put(TOLERANCE, tolerance);
        return payload;
    }
}
