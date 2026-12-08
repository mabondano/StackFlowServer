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

import java.util.Locale;
import java.util.Set;
import java.util.StringJoiner;

/**
 * Text of the request log line, pure Java (rule R8). Example:
 * <pre>GET /stackflow/api/v1/jobs?status=RUNNING -&gt; 200 (12 ms) [correlationId=7f3c…]</pre>
 *
 * <p>No secrets reach the log: bodies and headers are never part of the line, and in the query
 * string the values of parameters with a sensitive name ({@code password}, {@code token},
 * {@code apiKey}, ...) are replaced by {@value #MASK}.</p>
 */
public final class RequestLogLine {

    /** Replaces the value of a sensitive query parameter. */
    public static final String MASK = "***";

    private static final Set<String> SENSITIVE = Set.of(
            "password", "passwd", "pwd", "secret", "token", "access_token", "refresh_token",
            "apikey", "api_key", "api-key", "key", "authorization", "jwt");

    private RequestLogLine() {
    }

    /**
     * The log line.
     *
     * @param query the raw query string without {@code ?}; may be {@code null} or empty
     */
    public static String format(String method, String path, String query, int status, long durationMs,
            String correlationId) {
        StringBuilder line = new StringBuilder()
                .append(method).append(' ').append(path);
        String safeQuery = maskQuery(query);
        if (!safeQuery.isEmpty()) {
            line.append('?').append(safeQuery);
        }
        line.append(" -> ").append(status).append(" (").append(durationMs).append(" ms)");
        if (correlationId != null) {
            line.append(" [correlationId=").append(correlationId).append(']');
        }
        return line.toString();
    }

    /** The query string with the values of sensitive parameters masked; empty for no query. */
    static String maskQuery(String query) {
        if (query == null || query.isEmpty()) {
            return "";
        }
        StringJoiner parts = new StringJoiner("&");
        for (String part : query.split("&", -1)) {
            int eq = part.indexOf('=');
            String name = eq < 0 ? part : part.substring(0, eq);
            if (eq >= 0 && isSensitive(name)) {
                parts.add(name + "=" + MASK);
            } else {
                parts.add(part);
            }
        }
        return parts.toString();
    }

    private static boolean isSensitive(String name) {
        return SENSITIVE.contains(name.toLowerCase(Locale.ROOT));
    }
}
