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
package com.merlab.stackflow.contract.data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Response of {@code POST /db-connections/{id}/test}: whether StackFlow could open the connection.
 *
 * <p>A failed test is still a {@code 200} with {@code success = false}: the request worked, the database did
 * not. The message never contains the password.</p>
 *
 * <p>Example: {@code {"success":true,"message":"connected","latencyMs":18,"serverVersion":"PostgreSQL 16.4"}}</p>
 *
 * @param success       whether the connection was opened
 * @param message       short result or error text (e.g. {@code connection refused})
 * @param latencyMs     time to connect in milliseconds; {@code null} when it failed
 * @param serverVersion product and version reported by the database; {@code null} when it failed
 */
public record DbConnectionTestDTO(
        boolean success,
        @NotBlank String message,
        @PositiveOrZero Long latencyMs,
        String serverVersion) {
}
