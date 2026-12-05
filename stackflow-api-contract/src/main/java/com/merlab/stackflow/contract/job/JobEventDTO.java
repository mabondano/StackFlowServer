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
package com.merlab.stackflow.contract.job;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * One progress event of a job (table {@code job_events}), as emitted by the engine while the job runs.
 *
 * <p>Example: {@code {"sequence":3,"timestamp":"2026-12-05T12:00:02Z","node":"fft","status":"COMPLETED",
 * "message":"1024 samples"}}</p>
 *
 * @param sequence  position of the event in its job, starting at 1 and growing by one
 * @param timestamp when the event happened, ISO-8601 text
 * @param node      step, operator or flow node that emitted it; optional
 * @param status    engine-defined state of that node (e.g. {@code STARTED}, {@code COMPLETED}); at most 50
 *                  characters, not one of {@link JobStatuses}
 * @param message   free text; optional
 */
public record JobEventDTO(
        @Positive long sequence,
        @NotBlank String timestamp,
        @Size(max = 200) String node,
        @NotBlank @Size(max = 50) String status,
        String message) {
}
