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

import com.merlab.stackflow.contract.common.ApiPaths;
import java.util.Set;

/**
 * Which requests need no login (C3.3, DISENO_REST_UNIFICADO §5.1): {@code GET /health/live},
 * {@code GET /health/ready} and {@code POST /auth/login}. Every other path of the API needs a valid token, also a
 * path that does not exist (401 before 404, so the API does not tell strangers which paths exist). Pure Java (R8).
 * The OpenAPI document and Swagger UI ({@code /stackflow/q/...}) are not part of the API and are not filtered.
 */
public final class AuthRules {

    private static final Set<String> PUBLIC = Set.of(
            "GET " + ApiPaths.Health.RESOURCE + ApiPaths.Health.LIVE,
            "GET " + ApiPaths.Health.RESOURCE + ApiPaths.Health.READY,
            "POST " + ApiPaths.Auth.RESOURCE + ApiPaths.Auth.LOGIN);

    private AuthRules() {
    }

    /**
     * @param method HTTP method
     * @param path   path of the request, with or without {@value ApiPaths#API_BASE} in front
     * @return {@code true} if the request needs no token
     */
    public static boolean isPublic(String method, String path) {
        return method != null && PUBLIC.contains(method.toUpperCase(java.util.Locale.ROOT) + " " + apiPath(path));
    }

    /** The path inside the API: {@code /stackflow/api/v1/health/live/} → {@code /health/live}. */
    static String apiPath(String path) {
        if (path == null || path.isEmpty()) {
            return "/";
        }
        String p = path.startsWith("/") ? path : "/" + path;
        int base = p.indexOf(ApiPaths.API_BASE + "/");
        if (base >= 0) {
            p = p.substring(base + ApiPaths.API_BASE.length());
        } else if (p.endsWith(ApiPaths.API_BASE)) {
            p = "/";
        }
        while (p.length() > 1 && p.endsWith("/")) {
            p = p.substring(0, p.length() - 1);
        }
        return p;
    }
}
