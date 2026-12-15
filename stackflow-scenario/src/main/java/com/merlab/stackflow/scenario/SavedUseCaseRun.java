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

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * One run of a use case (GSM11.3, DISENO_GSM §7).
 *
 * @param status    {@code RUNNING}, {@code COMPLETED}, {@code FAILED} or {@code CANCELLED}
 * @param config    copy of the configuration
 * @param output    name of the step whose result is the one of the use case; {@code null} if it had no steps
 * @param errorCode {@code null} without an error
 */
public record SavedUseCaseRun(long id, long useCaseId, String jobId, String status, Long userId, Map<String, Object> config,
        String output, List<Step> steps, String errorCode, String errorMessage, Instant startedAt, Instant finishedAt) {

    /**
     * One step and what came out; {@code null} for everything that it does not have (yet).
     *
     * @param step          copy of the step that ran
     * @param status        also {@code PENDING}, and {@code SKIPPED} if an earlier step stopped the run
     * @param scenarioRunId the run in the history of the scenario
     * @param outputs       its stack in JSON, as in {@code StackElementDTO}
     * @param saved         references of what it has stored
     * @param comparison    in JSON: {@code equal}, {@code differenceCount}, {@code differences} and {@code tolerance}
     */
    public record Step(UseCaseStep step, String status, Long scenarioRunId, List<Map<String, Object>> outputs,
            Map<String, Double> metrics, List<String> saved, Map<String, Object> comparison, String errorCode,
            String errorMessage, Instant startedAt, Instant finishedAt) {
    }
}
