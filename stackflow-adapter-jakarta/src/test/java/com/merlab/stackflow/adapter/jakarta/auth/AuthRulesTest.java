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
package com.merlab.stackflow.adapter.jakarta.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** {@link AuthRules} (C3.3): only health and login are public. */
class AuthRulesTest {

    @ParameterizedTest
    @CsvSource({
        "GET,  /stackflow/api/v1/health/live",
        "GET,  /stackflow/api/v1/health/ready",
        "get,  /stackflow/api/v1/health/ready/",
        "POST, /stackflow/api/v1/auth/login",
        "GET,  /api/v1/health/live",
        "GET,  health/live"})
    void publicRequests(String method, String path) {
        assertTrue(AuthRules.isPublic(method, path), method + " " + path);
    }

    @ParameterizedTest
    @CsvSource({
        "GET,    /stackflow/api/v1/info",
        "GET,    /stackflow/api/v1/auth/me",
        "GET,    /stackflow/api/v1/auth/login",
        "POST,   /stackflow/api/v1/health/live",
        "GET,    /stackflow/api/v1/health",
        "GET,    /stackflow/api/v1/users",
        "DELETE, /stackflow/api/v1/users/3",
        "GET,    /stackflow/api/v1/health/live/extra",
        "GET,    /stackflow/api/v1/no-such-endpoint",
        "GET,    /stackflow/api/v1",
        "GET,    /stackflow/api/v1/health/../users"})
    void everythingElseNeedsAToken(String method, String path) {
        assertFalse(AuthRules.isPublic(method, path), method + " " + path);
    }

    @ParameterizedTest
    @CsvSource({
        "/stackflow/api/v1/health/live/, /health/live",
        "/stackflow/api/v1,              /",
        "/stackflow/api/v1/,             /",
        "'',                             /",
        "users,                          /users"})
    void apiPathDropsTheBaseAndTrailingSlashes(String path, String expected) {
        assertEquals(expected, AuthRules.apiPath(path));
    }

    @org.junit.jupiter.api.Test
    void noMethodIsNeverPublic() {
        assertFalse(AuthRules.isPublic(null, "/stackflow/api/v1/health/live"));
        assertFalse(AuthRules.isPublic("GET", null));
    }
}
