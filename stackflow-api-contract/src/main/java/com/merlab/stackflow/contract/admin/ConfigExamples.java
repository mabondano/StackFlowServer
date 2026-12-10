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

/**
 * Real JSON examples of {@code /admin/config} (C5.2), for the OpenAPI documentation ({@code @ExampleObject}) and for
 * clients. {@code ConfigExamplesTest} reads each one into its DTO and validates it.
 */
public final class ConfigExamples {

    /** {@code PUT /admin/config/stackflow.cors.origins}: FlowScope in development, as by default. */
    public static final String SAVE_CORS = """
            {"key":"stackflow.cors.origins","value":"http://localhost:5173","type":"STRING"}""";

    /** {@code PUT /admin/config/stackflow.cors.origins}: two web pages may call the API. */
    public static final String SAVE_CORS_TWO = """
            {"key":"stackflow.cors.origins","value":"http://localhost:5173,https://flowscope.merlab.local",
             "type":"STRING"}""";

    /** Answer of {@code PUT}. */
    public static final String ENTRY = """
            {"key":"stackflow.cors.origins","value":"http://localhost:5173","type":"STRING",
             "updatedAt":"2026-12-10T12:00:00Z"}""";

    /** {@code GET /admin/config}. */
    public static final String LIST = """
            [{"key":"stackflow.cors.origins","value":"http://localhost:5173","type":"STRING",
              "updatedAt":"2026-12-10T12:00:00Z"}]""";

    /** 400: the key in the body is not the one in the path. */
    public static final String ERROR_KEY_MISMATCH = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"a8d35f17-4c62-49eb-b07d-2f9e1c6b8a54",
             "details":[{"field":"key","message":"must be the key in the path: stackflow.cors.origins"}]}""";

    /** 400: secrets are not stored in the database. */
    public static final String ERROR_SECRET = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"d1e74b90-8f3a-4c25-96b1-7a0c5e2d9f68",
             "details":[{"field":"key",
                         "message":"secrets are not stored here, but in config/stackflow.local.properties"}]}""";

    /** 404: no entry with this key. */
    public static final String ERROR_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"Configuration entry not found: charts.max-points",
             "correlationId":"36c9e2a5-b7f4-4d18-8e50-c1d6f3a09b72","details":[]}""";

    private ConfigExamples() {
    }
}
