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

import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import java.time.Instant;

/**
 * One version of the pipeline of a project (GSM2.3).
 *
 * @param projectId the project
 * @param version   its number, from 1; {@code null} if the project has no pipeline yet
 * @param current   whether it is the version in use
 * @param program   its steps
 * @param createdBy id of the user who saved it; {@code null} if that user was deleted
 * @param createdAt when it was saved; {@code null} if the project has no pipeline yet
 */
public record SavedPipeline(long projectId, Integer version, boolean current, PipelineDefinition program, Long createdBy,
        Instant createdAt) {
}
