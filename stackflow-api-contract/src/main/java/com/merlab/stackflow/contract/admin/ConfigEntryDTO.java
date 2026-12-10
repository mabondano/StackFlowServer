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

import com.merlab.stackflow.contract.common.ValueTypes;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * One server configuration entry (table {@code config}), for {@code /admin/config} (ADMIN).
 *
 * <p>{@code GET /admin/config} returns a list of these; {@code PUT /admin/config/{key}} creates or replaces
 * one, and its {@code key} must equal the key in the path (otherwise 400); {@code DELETE /admin/config/{key}}
 * removes one. {@code updatedAt} is set by the server and ignored in a request. Secrets (passwords, API keys)
 * do not belong here: they stay in {@code config/stackflow.local.properties}.</p>
 *
 * <p>Example: {@code {"key":"modelforge.url","value":"http://macmini:8080","type":"STRING",
 * "updatedAt":"2026-12-05T12:00:00Z"}}</p>
 *
 * @param key       entry name: letters, digits, {@code .}, {@code _} or {@code -}, at most 150 characters
 * @param value     value as text; may be {@code null}
 * @param type      how to read {@code value}, see {@link ValueTypes}; optional
 * @param updatedAt last change as ISO-8601 text; only in responses
 */
public record ConfigEntryDTO(
        @NotBlank @Size(max = 150) @Pattern(regexp = "[A-Za-z0-9._-]+") String key,
        String value,
        @Pattern(regexp = ValueTypes.PATTERN) String type,
        String updatedAt) {
}
