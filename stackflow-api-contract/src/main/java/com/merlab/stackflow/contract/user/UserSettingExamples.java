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

/**
 * Real JSON examples of {@code /users/me/settings} (C4.1), for the OpenAPI documentation ({@code @ExampleObject}) and
 * for clients. {@code UserSettingExamplesTest} reads each one into its DTO and validates it.
 */
public final class UserSettingExamples {

    /** {@code PUT /users/me/settings}: one setting of each type. */
    public static final String SAVE = """
            [{"key":"ui.theme","value":"dark","type":"STRING"},
             {"key":"charts.max-points","value":"5000","type":"NUMBER"},
             {"key":"trading.demo_only","value":"true","type":"BOOLEAN"},
             {"key":"dashboard.layout","value":"{\\"columns\\":3}","type":"JSON"}]""";

    /** {@code PUT /users/me/settings}: only one key; without type it is a STRING. */
    public static final String SAVE_ONE = """
            [{"key":"ui.language","value":"es"}]""";

    /** Answer of {@code GET} and {@code PUT}: all settings, ordered by key. */
    public static final String LIST = """
            [{"key":"charts.max-points","value":"5000","type":"NUMBER","updatedAt":"2026-12-10T12:00:00Z"},
             {"key":"dashboard.layout","value":"{\\"columns\\":3}","type":"JSON","updatedAt":"2026-12-10T12:00:00Z"},
             {"key":"trading.demo_only","value":"true","type":"BOOLEAN","updatedAt":"2026-12-10T12:00:00Z"},
             {"key":"ui.theme","value":"dark","type":"STRING","updatedAt":"2026-12-10T12:00:00Z"}]""";

    /** 400: a type that does not exist. */
    public static final String ERROR_VALIDATION = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"3c7e1f52-90ab-4d36-8e04-b5d2a7f6c819",
             "details":[{"field":"type","message":"must match \\"STRING|NUMBER|BOOLEAN|JSON\\""}]}""";

    private UserSettingExamples() {
    }
}
