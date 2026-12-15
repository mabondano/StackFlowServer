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
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Which scenarios to run (GSM6.1): the payload of an {@code ML_SCENARIO} job.
 *
 * @param scenarioIds 1 to {@value #MAX_SCENARIOS}, each one once
 */
public record ScenarioRunOrder(List<Long> scenarioIds, Revision revision) {

    /** Most scenarios in one job. */
    public static final int MAX_SCENARIOS = 500;

    private static final String SCENARIO_IDS = "scenarioIds";
    private static final String REVISION = "revision";

    public ScenarioRunOrder {
        scenarioIds = scenarioIds.stream().distinct().toList();
    }

    /** @throws ValidationFailedException (400) if a field is wrong; the detail names it */
    public static ScenarioRunOrder of(Map<String, Object> payload) {
        payload.keySet().stream().filter(name -> !Set.of(SCENARIO_IDS, REVISION).contains(name)).findFirst()
                .ifPresent(name -> {
                    throw invalid(name, "unknown field");
                });
        if (!(payload.get(SCENARIO_IDS) instanceof Collection<?> list) || list.isEmpty()
                || list.size() > MAX_SCENARIOS) {
            throw invalid(SCENARIO_IDS, "must be a list of 1 to " + MAX_SCENARIOS + " scenarios");
        }
        Set<Long> ids = new LinkedHashSet<>();
        for (Object id : list) {
            if (!(id instanceof Integer || id instanceof Long) || ((Number) id).longValue() < 1) {
                throw invalid(SCENARIO_IDS, "must be whole numbers from 1");
            }
            ids.add(((Number) id).longValue());
        }
        return new ScenarioRunOrder(List.copyOf(ids), revision(payload.get(REVISION)));
    }

    private static Revision revision(Object value) {
        if (value == null) {
            return Revision.FIXED;
        }
        try {
            return Revision.valueOf(value.toString());
        } catch (IllegalArgumentException e) {
            throw invalid(REVISION, "must be FIXED or LATEST");
        }
    }

    public Map<String, Object> toPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(SCENARIO_IDS, scenarioIds);
        payload.put(REVISION, revision.name());
        return payload;
    }

    private static ValidationFailedException invalid(String field, String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail(field, message)));
    }
}
