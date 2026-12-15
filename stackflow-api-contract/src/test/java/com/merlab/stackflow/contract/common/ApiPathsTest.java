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
package com.merlab.stackflow.contract.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Checks that every route in {@link ApiPaths} is well formed and that no two routes collide. */
class ApiPathsTest {

    private static final Pattern PARAM = Pattern.compile("\\{([^/{}]+)}");
    private static final Pattern WELL_FORMED = Pattern.compile("(/([a-z0-9-]+|\\{[a-zA-Z]+}))+");

    /** Full REST routes (resource + sub-path), keyed by "Area.CONSTANT". */
    private static Map<String, String> restRoutes() throws IllegalAccessException {
        Map<String, String> routes = new LinkedHashMap<>();
        for (Class<?> area : ApiPaths.class.getDeclaredClasses()) {
            if (area == ApiPaths.Params.class || area == ApiPaths.WebSockets.class) {
                continue;
            }
            String resource = constant(area, "RESOURCE");
            routes.put(area.getSimpleName() + ".RESOURCE", resource);
            for (Field f : constants(area)) {
                if (!f.getName().equals("RESOURCE")) {
                    routes.put(area.getSimpleName() + "." + f.getName(), resource + f.get(null));
                }
            }
        }
        return routes;
    }

    private static List<Field> constants(Class<?> type) {
        List<Field> fields = new ArrayList<>();
        for (Field f : type.getDeclaredFields()) {
            int m = f.getModifiers();
            if (Modifier.isStatic(m) && Modifier.isFinal(m) && f.getType() == String.class) {
                fields.add(f);
            }
        }
        return fields;
    }

    private static String constant(Class<?> type, String name) throws IllegalAccessException {
        for (Field f : constants(type)) {
            if (f.getName().equals(name)) {
                return (String) f.get(null);
            }
        }
        throw new AssertionError(type.getSimpleName() + " has no " + name);
    }

    private static Set<String> paramNames() throws IllegalAccessException {
        Set<String> names = new HashSet<>();
        for (Field f : constants(ApiPaths.Params.class)) {
            names.add((String) f.get(null));
        }
        return names;
    }

    @Test
    void everyRouteIsWellFormed() throws Exception {
        for (Map.Entry<String, String> route : restRoutes().entrySet()) {
            assertTrue(WELL_FORMED.matcher(route.getValue()).matches(),
                    route.getKey() + " is not a well-formed path: " + route.getValue());
        }
        for (Field f : constants(ApiPaths.WebSockets.class)) {
            String path = (String) f.get(null);
            assertTrue(path.startsWith("/ws/") && WELL_FORMED.matcher(path).matches(),
                    "WebSockets." + f.getName() + " is not a well-formed WebSocket path: " + path);
        }
    }

    @Test
    void everyPathParameterHasADeclaredName() throws Exception {
        Set<String> declared = paramNames();
        List<String> all = new ArrayList<>(restRoutes().values());
        for (Field f : constants(ApiPaths.WebSockets.class)) {
            all.add((String) f.get(null));
        }
        for (String path : all) {
            Matcher m = PARAM.matcher(path);
            while (m.find()) {
                assertTrue(declared.contains(m.group(1)), "undeclared path parameter {" + m.group(1) + "} in " + path);
            }
        }
    }

    @Test
    void noTwoRoutesCollide() throws Exception {
        Map<String, String> seen = new LinkedHashMap<>();
        for (Map.Entry<String, String> route : restRoutes().entrySet()) {
            // Two routes collide if they are equal once parameter names are ignored.
            String shape = PARAM.matcher(route.getValue()).replaceAll("{}");
            String other = seen.put(shape, route.getKey());
            assertTrue(other == null, route.getKey() + " collides with " + other + ": " + route.getValue());
        }
    }

    @Test
    void basePathsMatchTheDeployment() {
        assertEquals("/stackflow", ApiPaths.CONTEXT_ROOT);
        assertEquals("/api/v1", ApiPaths.API_BASE);
    }

    @Test
    void keyRoutesOfTheDesignArePresent() throws Exception {
        Set<String> routes = new HashSet<>(restRoutes().values());
        for (String expected : List.of(
                "/health/ready", "/info", "/jobs/{jobId}/result", "/operations/{token}/execute",
                "/stack/sessions/{id}/apply", "/signals/import", "/projects/{id}/pipeline/runs",
                "/scenarios/{id}/runs/{a}/compare/{b}", "/scenarios/runs",
                "/workspaces/{id}", "/usecases/{id}", "/models/{id}/train", "/rag/query",
                "/rag/conversations/{sessionId}/messages", "/rag/runs/{jobId}/export", "/modelforge/status")) {
            assertTrue(routes.contains(expected), "missing route " + expected);
        }
    }
}
