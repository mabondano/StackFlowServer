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
 * An old version of a scenario or a use case ({@code /archives}, G5, DA-018). Response only: the server keeps the state
 * before each change on its own.
 *
 * <p>{@code GET /archives?entityType=&entityId=} lists versions without {@code content}; {@code GET /archives/{id}} returns
 * it, too: the fields of the request body of {@code /scenarios} or {@code /usecases} at that time.
 * {@code POST /archives/{id}/rollback} brings it back ({@link RollbackDTO}). A pipeline has versions of its own, see
 * {@code /projects/{id}/pipeline/versions}, and results stay in the runs.</p>
 *
 * <p>Only the last versions of each object are kept, 50 unless the server is configured otherwise. They are deleted together
 * with their object.</p>
 *
 * <p>Example: {@code {"id":40,"entityType":"SCENARIO","entityId":6,"version":3,"description":"before a change",
 * "sizeBytes":212,"createdBy":1,"createdAt":"2026-12-15T12:00:00Z"}}</p>
 *
 * @param id          archive id
 * @param entityType  {@code SCENARIO} or {@code USE_CASE}
 * @param entityId    id of the scenario or the use case
 * @param version     number of the version of that object, from 1
 * @param description why it was kept, at most 500 characters
 * @param content     the object as JSON; only in {@code GET /archives/{id}}
 * @param sizeBytes   size of {@code content} in bytes
 * @param createdBy   who made the change; {@code null} if that user was deleted
 * @param createdAt   when the change was made (ISO-8601)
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
        @NotBlank String createdAt) {

    public static final String SCENARIO = "SCENARIO";
    public static final String USE_CASE = "USE_CASE";

    /** What has old versions here. */
    public static final String ENTITY_TYPE_PATTERN = SCENARIO + "|" + USE_CASE;
}
