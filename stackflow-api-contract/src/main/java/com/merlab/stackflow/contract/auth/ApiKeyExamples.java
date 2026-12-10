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
package com.merlab.stackflow.contract.auth;

/**
 * Real JSON examples of {@code /api-keys} (C3.5), for the OpenAPI documentation ({@code @ExampleObject}) and for
 * clients. {@code ApiKeyExamplesTest} reads each one into its DTO and validates it. The secret opens nothing.
 */
public final class ApiKeyExamples {

    /** {@code POST /api-keys}: a key that does not expire. */
    public static final String CREATE = """
            {"name":"trading-bot"}""";

    /** {@code POST /api-keys}: a key that stops working on its own. */
    public static final String CREATE_EXPIRING = """
            {"name":"audio-import","expiresAt":"2030-12-31T23:00:00Z"}""";

    /** Answer of {@code POST /api-keys}: the only time the secret is shown. */
    public static final String CREATED = """
            {"key":{"id":7,"name":"trading-bot","prefix":"sfk_3f9a","createdAt":"2026-12-10T12:00:00Z"},
             "secret":"sfk_3f9aT1xVbQ7mZkC2hR8wLdY5uJ0nEoS4pGiA6fKtWcX"}""";

    /** {@code GET /api-keys}: the keys of the logged-in user, without secrets. */
    public static final String LIST = """
            [{"id":7,"name":"trading-bot","prefix":"sfk_3f9a","createdAt":"2026-12-10T12:00:00Z",
              "lastUsedAt":"2026-12-10T12:30:00Z"},
             {"id":9,"name":"audio-import","prefix":"sfk_Qe71","createdAt":"2026-12-10T12:05:00Z",
              "expiresAt":"2030-12-31T23:00:00Z"}]""";

    /** 400: the expiry lies in the past. */
    public static final String ERROR_VALIDATION = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"6a0d3c8e-2f71-4b95-a4de-8c1b7f5e9032",
             "details":[{"field":"expiresAt","message":"must be in the future"}]}""";

    /** 404: no such key, or it belongs to someone else. */
    public static final String ERROR_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"API key not found: 42",
             "correlationId":"f14b9e07-63ad-4c28-9d5f-0b7e2a8c6d13","details":[]}""";

    private ApiKeyExamples() {
    }
}
