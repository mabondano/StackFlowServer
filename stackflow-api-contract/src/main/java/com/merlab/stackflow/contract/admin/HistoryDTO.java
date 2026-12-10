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
package com.merlab.stackflow.contract.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * One audit entry (table {@code history}), as returned by {@code GET /history?entity=&user=&from=&to=}
 * (AUDITOR), usually inside a {@code PageDTO}. History is written by the server only; there is no request
 * body for it.
 *
 * <p>Example: {@code {"id":120,"userId":1,"username":"merly","entityType":"PIPELINE","entityId":9,
 * "action":"UPDATE","description":"version 3 is now current","date":"2026-12-05T12:00:00Z"}}</p>
 *
 * @param id          entry id
 * @param userId      user who made the change; {@code null} if it was deleted since
 * @param username    name of the user who made the change; stays when the user is deleted
 * @param entityType  kind of entity changed, e.g. {@code PIPELINE}, {@code USER}; at most 100 characters
 * @param entityId    id of the entity changed; {@code null} for actions without one (e.g. LOGIN)
 * @param action      what happened, e.g. {@code CREATE}, {@code UPDATE}, {@code DELETE}; at most 50 characters
 * @param description free text; optional
 * @param date        when it happened, ISO-8601 text
 */
public record HistoryDTO(
        @Positive long id,
        @Positive Long userId,
        String username,
        @Size(max = 100) String entityType,
        @Positive Long entityId,
        @NotBlank @Size(max = 50) String action,
        String description,
        @NotBlank String date) {
}
