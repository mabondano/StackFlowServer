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
 * Body and response of {@code POST /archives/{id}/rollback}: gives a scenario or a use case its old content again.
 *
 * <p>A rollback loses nothing. The server first keeps the current state ({@code backupArchiveId}), so the rollback can
 * itself be taken back. The runs stay.</p>
 *
 * <p>In the body only {@code reason} is read, and the body is optional. Example response:
 * {@code {"reason":"bad window","archiveId":40,"entityType":"SCENARIO","entityId":6,"backupArchiveId":41,
 * "rolledBackAt":"2026-12-15T13:00:00Z"}}</p>
 *
 * @param reason          why, at most 400 characters; optional, kept in the description of the backup
 * @param archiveId       version that is back; only in responses (it is in the path)
 * @param entityType      {@code SCENARIO} or {@code USE_CASE}; only in responses
 * @param entityId        id of the scenario or the use case; only in responses
 * @param backupArchiveId version with the state before the rollback; only in responses, {@code null} if it was the same
 * @param rolledBackAt    when (ISO-8601); only in responses
 */
public record RollbackDTO(
        @Size(max = 400) String reason,
        @Positive Long archiveId,
        @Pattern(regexp = ArchiveDTO.ENTITY_TYPE_PATTERN) String entityType,
        @Positive Long entityId,
        @Positive Long backupArchiveId,
        String rolledBackAt) {

    /** A request body. */
    public static RollbackDTO request(String reason) {
        return new RollbackDTO(reason, null, null, null, null, null);
    }
}
