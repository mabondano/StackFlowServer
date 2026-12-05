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
package com.merlab.stackflow.contract.user;

import com.merlab.stackflow.contract.common.ValueTypes;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * One personal setting of the current user ({@code /users/me/settings}, table {@code user_settings}).
 *
 * <p>{@code GET /users/me/settings} returns a list of these; {@code PUT /users/me/settings} takes a list and
 * creates or replaces each key given. {@code updatedAt} is set by the server and ignored in a request.</p>
 *
 * <p>Example: {@code {"key":"ui.theme","value":"dark","type":"STRING","updatedAt":"2026-12-05T12:00:00Z"}}</p>
 *
 * @param key       setting name: letters, digits, {@code .}, {@code _} or {@code -}, at most 100 characters
 * @param value     setting value as text; may be {@code null}
 * @param type      how to read {@code value}: {@code STRING}, {@code NUMBER}, {@code BOOLEAN} or {@code JSON};
 *                  optional, {@code STRING} when missing
 * @param updatedAt last change as ISO-8601 text; only in responses
 */
public record UserSettingDTO(
        @NotBlank @Size(max = 100) @Pattern(regexp = "[A-Za-z0-9._-]+") String key,
        String value,
        @Pattern(regexp = ValueTypes.PATTERN) String type,
        String updatedAt) {
}
