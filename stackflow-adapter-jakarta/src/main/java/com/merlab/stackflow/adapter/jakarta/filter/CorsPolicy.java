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

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * CORS rules, pure Java (rule R8): which browser origins may call the API and which headers they get.
 *
 * <p>Default: only FlowScope in development, {@value #FLOWSCOPE_DEV}. The token travels in the
 * {@code Authorization} header (no cookies), so credentials are not allowed. Making the origins
 * configurable belongs to the {@code ConfigProvider} of step C5.1 (rule R6).</p>
 */
public final class CorsPolicy {

    /** FlowScope dev server (Vite). */
    public static final String FLOWSCOPE_DEV = "http://localhost:5173";

    static final String ALLOW_METHODS = "GET, POST, PUT, PATCH, DELETE, OPTIONS";
    static final String ALLOW_HEADERS = "Authorization, Content-Type, X-API-Key, " + CorrelationIds.HEADER;
    static final String MAX_AGE_SECONDS = "3600";

    private final Set<String> allowedOrigins;

    public CorsPolicy(Set<String> allowedOrigins) {
        this.allowedOrigins = Set.copyOf(allowedOrigins);
    }

    /** The default policy: FlowScope dev only. */
    public static CorsPolicy flowScopeDev() {
        return new CorsPolicy(Set.of(FLOWSCOPE_DEV));
    }

    /** {@code true} if a browser page from this origin may call the API. */
    public boolean allows(String origin) {
        return origin != null && allowedOrigins.contains(origin);
    }

    /** {@code true} for a CORS preflight: {@code OPTIONS} with {@code Access-Control-Request-Method}. */
    public static boolean isPreflight(String method, String requestedMethod) {
        return "OPTIONS".equalsIgnoreCase(method) && requestedMethod != null;
    }

    /** Headers of every response to an allowed origin; empty for any other origin. */
    public Map<String, String> responseHeaders(String origin) {
        Map<String, String> headers = new LinkedHashMap<>();
        if (allows(origin)) {
            headers.put("Access-Control-Allow-Origin", origin);
            headers.put("Access-Control-Expose-Headers", CorrelationIds.HEADER);
            headers.put("Vary", "Origin");
        }
        return headers;
    }

    /** Headers of the preflight answer for an allowed origin; empty for any other origin. */
    public Map<String, String> preflightHeaders(String origin) {
        Map<String, String> headers = responseHeaders(origin);
        if (!headers.isEmpty()) {
            headers.put("Access-Control-Allow-Methods", ALLOW_METHODS);
            headers.put("Access-Control-Allow-Headers", ALLOW_HEADERS);
            headers.put("Access-Control-Max-Age", MAX_AGE_SECONDS);
        }
        return headers;
    }
}
