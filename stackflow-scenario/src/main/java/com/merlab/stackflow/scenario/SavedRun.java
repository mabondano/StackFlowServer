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

import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.pipeline.PipelineRun.UsedData;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * One run of a scenario (GSM6.1, DISENO_GSM §5).
 *
 * @param status     {@code RUNNING}, {@code COMPLETED}, {@code FAILED} or {@code CANCELLED}
 * @param revision   {@code null} for a run of v1
 * @param data       empty until it completes
 * @param outputs    the final stack in JSON, as in {@code StackElementDTO}; {@code null} until it completes
 * @param errorCode  {@code null} without an error
 */
public record SavedRun(long id, long scenarioId, String jobId, String status, Long userId, Long projectId,
        Integer pipelineVersion, String revision, List<PipelineStep> steps, Map<String, Object> config,
        List<UsedData> data, List<Map<String, Object>> outputs, Map<String, Double> metrics, String errorCode,
        String errorMessage, Instant startedAt, Instant finishedAt) {
}
