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
package com.merlab.stackflow.contract.archive;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Body and response of {@code POST /archives/{id}/rollback}: puts a pipeline or a scenario back to an archived
 * version.
 *
 * <p>A rollback never deletes anything. The server first archives the current state ({@code backupArchiveId}),
 * so the rollback can itself be undone; then it saves the archived content as the entity's new state (for a
 * pipeline, a new version that becomes the current one). An archive of a job result gives 409.</p>
 *
 * <p>In the body only {@code reason} is read, and the body is optional. Example response:
 * {@code {"reason":"bad cutoff","archiveId":40,"entityType":"PIPELINE","entityId":9,"backupArchiveId":41,
 * "newVersion":5,"rolledBackAt":"2026-12-05T13:00:00Z"}}</p>
 *
 * @param reason          why, at most 500 characters; optional, kept in the history
 * @param archiveId       archive restored; only in responses (it is in the path)
 * @param entityType      {@code PIPELINE} or {@code SCENARIO}; only in responses
 * @param entityId        entity restored; only in responses
 * @param backupArchiveId archive of the state before the rollback; only in responses
 * @param newVersion      for a pipeline, the version created and now current; otherwise {@code null}
 * @param rolledBackAt    when (ISO-8601); only in responses
 */
public record RollbackDTO(
        @Size(max = 500) String reason,
        @Positive Long archiveId,
        @Pattern(regexp = "PIPELINE|SCENARIO") String entityType,
        @Positive Long entityId,
        @Positive Long backupArchiveId,
        @Positive Integer newVersion,
        String rolledBackAt) {

    /** A request body. */
    public static RollbackDTO request(String reason) {
        return new RollbackDTO(reason, null, null, null, null, null, null);
    }
}
