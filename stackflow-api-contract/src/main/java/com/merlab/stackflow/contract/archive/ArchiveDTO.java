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

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * An archived version of a pipeline, a scenario or a job result ({@code /archives}, Archiving; new table
 * {@code archives}). Response only: the server archives on its own, before each change and after each result.
 *
 * <p>{@code GET /archives?entityType=&entityId=} lists versions without {@code content};
 * {@code GET /archives/{id}} returns it with {@code content}, the full JSON of the entity at that moment (a
 * {@code PipelineDTO}, a {@code ScenarioDTO} or a {@code JobResultDTO}, chosen by {@code entityType}). Pipelines
 * and scenarios can be restored with {@code POST /archives/{id}/rollback} ({@link RollbackDTO}); job results
 * cannot ({@link #restorable()}).</p>
 *
 * <p>Archives older than the retention period are deleted; {@code expiresAt} says when, {@code null} if kept
 * forever.</p>
 *
 * <p>Example: {@code {"id":40,"entityType":"PIPELINE","entityId":9,"version":3,"description":"before update",
 * "sizeBytes":812,"createdBy":1,"createdAt":"2026-12-05T12:00:00Z","expiresAt":"2027-06-05T12:00:00Z"}}</p>
 *
 * @param id          archive id
 * @param entityType  {@code PIPELINE}, {@code SCENARIO} or {@code JOB_RESULT}
 * @param entityId    id of the archived entity (for a job result, its job id as a number)
 * @param version     archive number of that entity, from 1
 * @param description why it was archived, at most 500 characters; optional
 * @param content     the archived entity as JSON; only in {@code GET /archives/{id}}
 * @param sizeBytes   size of {@code content} in bytes
 * @param createdBy   user whose action archived it; {@code null} for jobs and timers
 * @param createdAt   when it was archived (ISO-8601)
 * @param expiresAt   when retention deletes it (ISO-8601); {@code null} if never
 */
public record ArchiveDTO(
        @NotNull @Positive Long id,
        @NotBlank @Pattern(regexp = ENTITY_TYPE_PATTERN) String entityType,
        @NotNull @Positive Long entityId,
        @NotNull @Min(1) Integer version,
        @Size(max = 500) String description,
        Object content,
        @PositiveOrZero Long sizeBytes,
        @Positive Long createdBy,
        @NotBlank String createdAt,
        String expiresAt) {

    /** The kinds of entity that are archived. */
    public static final String ENTITY_TYPE_PATTERN = "PIPELINE|SCENARIO|JOB_RESULT";

    /** Whether a rollback to this archive is possible (pipelines and scenarios). */
    public boolean restorable() {
        return "PIPELINE".equals(entityType) || "SCENARIO".equals(entityType);
    }

    /** The same archive without {@code content}, as in the list. */
    public ArchiveDTO withoutContent() {
        return new ArchiveDTO(id, entityType, entityId, version, description, null, sizeBytes, createdBy, createdAt,
                expiresAt);
    }
}
