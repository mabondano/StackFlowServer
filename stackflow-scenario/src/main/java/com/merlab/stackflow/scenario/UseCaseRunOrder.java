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
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Which use case to run (GSM11.3): the payload of an {@code ML_USE_CASE} job, {@code {"useCaseId":2}}. */
public record UseCaseRunOrder(long useCaseId) {

    static final String USE_CASE_ID = "useCaseId";

    /** @throws ValidationFailedException (400) if a field is wrong; the detail names it */
    public static UseCaseRunOrder of(Map<String, Object> payload) {
        payload.keySet().stream().filter(name -> !Set.of(USE_CASE_ID).contains(name)).findFirst().ifPresent(name -> {
            throw invalid(name, "unknown field");
        });
        Object id = payload.get(USE_CASE_ID);
        if (!(id instanceof Integer || id instanceof Long) || ((Number) id).longValue() < 1) {
            throw invalid(USE_CASE_ID, "must be a whole number from 1");
        }
        return new UseCaseRunOrder(((Number) id).longValue());
    }

    public Map<String, Object> toPayload() {
        return Map.of(USE_CASE_ID, useCaseId);
    }

    private static ValidationFailedException invalid(String field, String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail("payload." + field, message)));
    }
}
