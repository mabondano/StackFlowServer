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
package com.merlab.stackflow.adapter.jakarta.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CorsPolicyTest {

    private final CorsPolicy policy = CorsPolicy.of("http://localhost:5173");

    @Test
    void flowScopeDevIsAllowedByDefault() {
        assertTrue(policy.allows("http://localhost:5173"));
    }

    @Test
    void otherOriginsAreNotAllowed() {
        assertFalse(policy.allows("http://localhost:5174"));
        assertFalse(policy.allows("https://evil.example"));
        assertFalse(policy.allows("http://LOCALHOST:5173"));
        assertFalse(policy.allows(null));
    }

    @Test
    void preflightIsOptionsWithRequestedMethod() {
        assertTrue(CorsPolicy.isPreflight("OPTIONS", "POST"));
        assertFalse(CorsPolicy.isPreflight("OPTIONS", null));
        assertFalse(CorsPolicy.isPreflight("GET", "POST"));
    }

    @Test
    void preflightHeadersForAllowedOrigin() {
        assertEquals(Map.of(
                "Access-Control-Allow-Origin", "http://localhost:5173",
                "Access-Control-Expose-Headers", "X-Correlation-Id, Location",
                "Vary", "Origin",
                "Access-Control-Allow-Methods", "GET, POST, PUT, PATCH, DELETE, OPTIONS",
                "Access-Control-Allow-Headers", "Authorization, Content-Type, X-API-Key, X-Correlation-Id",
                "Access-Control-Max-Age", "3600"), policy.preflightHeaders("http://localhost:5173"));
    }

    @Test
    void noHeadersForOtherOrigins() {
        assertTrue(policy.preflightHeaders("https://evil.example").isEmpty());
        assertTrue(policy.responseHeaders("https://evil.example").isEmpty());
        assertTrue(policy.responseHeaders(null).isEmpty());
    }

    @Test
    void noCredentialsHeader() {
        assertFalse(policy.preflightHeaders("http://localhost:5173").containsKey("Access-Control-Allow-Credentials"));
    }

    @Test
    void otherOriginListsWork() {
        CorsPolicy custom = new CorsPolicy(Set.of("https://flowscope.merlab.local"));

        assertTrue(custom.allows("https://flowscope.merlab.local"));
        assertFalse(custom.allows("http://localhost:5173"));
    }

    /** C5.1: the setting is a list with commas. */
    @Test
    void theOriginsComeAsAListWithCommas() {
        CorsPolicy two = CorsPolicy.of(" http://localhost:5173 , https://flowscope.merlab.local,");
        assertTrue(two.allows("http://localhost:5173"));
        assertTrue(two.allows("https://flowscope.merlab.local"));
        assertFalse(two.allows(""));
        assertFalse(two.allows("https://evil.example"));
    }
}
