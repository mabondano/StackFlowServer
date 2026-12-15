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
package com.merlab.stackflow.contract.scenario;

import com.merlab.stackflow.contract.job.JobDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Answer of {@code POST /scenarios/runs} (DISENO_GSM §6): one job runs all the accepted scenarios, and the others say why
 * they were left out. Response only.
 *
 * <p>Example: {@code {"job":{"jobId":"0c7d52e1-9a34-4f6b-8e20-b1f7c93a5d48","type":"ML_SCENARIO","status":"PENDING",
 * "createdAt":"2026-12-15T12:00:00Z"},"accepted":[5],"skipped":[{"scenarioId":6,"reason":"NOT_READY",
 * "missing":["projectId"]},{"scenarioId":99,"reason":"NOT_FOUND","missing":[]}]}}</p>
 *
 * @param job      the job that runs them
 * @param accepted ids of the scenarios that run, in order
 * @param skipped  the others, with the reason
 */
public record ScenarioBatchRunDTO(
        @NotNull @Valid JobDTO job,
        @NotNull List<@NotNull Long> accepted,
        @NotNull List<@NotNull @Valid ScenarioSkippedDTO> skipped) {
}
