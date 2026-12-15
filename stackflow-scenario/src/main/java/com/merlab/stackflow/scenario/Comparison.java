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
package com.merlab.stackflow.scenario;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * How two runs of a scenario differ (GSM7.1).
 *
 * @param runA            the reference, in a regression
 * @param differenceCount how many there are; {@code differences} has only the first ones
 * @param changed         what was not the same before they ran: {@code program}, {@code config}, {@code data}. Then
 *                        different results may be right
 * @param tolerance       numbers that are not further apart are equal
 */
public record Comparison(long runA, long runB, int differenceCount, List<Difference> differences, List<String> changed,
        double tolerance) {

    /** Tolerance if nobody gives one. */
    public static final double DEFAULT_TOLERANCE = 1e-9;

    /** Most differences that are listed. */
    public static final int MAX_DIFFERENCES = 100;

    /**
     * One place.
     *
     * @param path  for example {@code outputs[0].value[3]} or {@code metrics.mse}
     * @param a     a number, a text or a boolean; {@code null} if there is nothing. Of a list only its size
     * @param delta distance of two numbers; otherwise {@code null}
     */
    public record Difference(String path, Object a, Object b, Double delta) {
    }

    public boolean equal() {
        return differenceCount == 0;
    }

    /** In JSON, as in {@code ScenarioCompareDTO}: for the result of a job. */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("runA", runA);
        map.put("runB", runB);
        map.put("equal", equal());
        map.put("differenceCount", differenceCount);
        map.put("differences", differences.stream().map(Comparison::toMap).toList());
        map.put("changed", changed);
        map.put("tolerance", tolerance);
        return map;
    }

    private static Map<String, Object> toMap(Difference difference) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("path", difference.path());
        putIfKnown(map, "a", difference.a());
        putIfKnown(map, "b", difference.b());
        putIfKnown(map, "delta", difference.delta());
        return map;
    }

    private static void putIfKnown(Map<String, Object> map, String name, Object value) {
        if (value != null) {
            map.put(name, value);
        }
    }
}
