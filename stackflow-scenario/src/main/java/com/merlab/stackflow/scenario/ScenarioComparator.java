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

import com.merlab.stackflow.pipeline.PipelineRun.UsedData;
import com.merlab.stackflow.scenario.Comparison.Difference;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * Compares two runs (GSM7.1): the results, number by number, and what they ran with. Plain Java.
 *
 * <p>Of a stack element its type and its value count, not its meta data. NaN is a text in JSON, so it equals NaN.</p>
 */
public final class ScenarioComparator {

    /** Longest path in the answer. */
    private static final int MAX_PATH = 300;

    private final double tolerance;
    private final List<Difference> differences = new ArrayList<>();
    private int count;

    private ScenarioComparator(double tolerance) {
        this.tolerance = tolerance;
    }

    /** @param tolerance 0 or more */
    public static Comparison compare(SavedRun a, SavedRun b, double tolerance) {
        if (!(tolerance >= 0)) {
            throw new IllegalArgumentException("tolerance must not be negative: " + tolerance);
        }
        ScenarioComparator results = new ScenarioComparator(tolerance);
        results.outputs(a.outputs() == null ? List.of() : a.outputs(), b.outputs() == null ? List.of() : b.outputs());
        results.maps("metrics", a.metrics(), b.metrics());
        return new Comparison(a.id(), b.id(), results.count, List.copyOf(results.differences), changed(a, b), tolerance);
    }

    /**
     * Compares two results that are no runs of a scenario (GSM11.2); the ids of the runs are 0.
     *
     * @param outputsA a stack in JSON, as in {@link SavedRun#outputs()}
     */
    static Comparison compare(List<Map<String, Object>> outputsA, Map<String, Double> metricsA,
            List<Map<String, Object>> outputsB, Map<String, Double> metricsB, double tolerance) {
        ScenarioComparator results = new ScenarioComparator(tolerance);
        results.outputs(outputsA, outputsB);
        results.maps("metrics", metricsA, metricsB);
        return new Comparison(0, 0, results.count, List.copyOf(results.differences), List.of(), tolerance);
    }

    private static List<String> changed(SavedRun a, SavedRun b) {
        List<String> changed = new ArrayList<>();
        if (!same(program(a), program(b))) {
            changed.add("program");
        }
        if (!same(a.config(), b.config())) {
            changed.add("config");
        }
        if (!fingerprints(a).equals(fingerprints(b))) { // the same values under another id are the same data
            changed.add("data");
        }
        return changed;
    }

    private static List<Object> program(SavedRun run) {
        return run.steps().stream().<Object>map(step -> List.of(step.kind().name(), step.operation(), step.params()))
                .toList();
    }

    private static List<String> fingerprints(SavedRun run) {
        return run.data().stream().map(UsedData::sha256).toList();
    }

    private static boolean same(Object a, Object b) {
        ScenarioComparator exact = new ScenarioComparator(0);
        exact.values("", a, b);
        return exact.count == 0;
    }

    private void outputs(List<Map<String, Object>> a, List<Map<String, Object>> b) {
        if (a.size() != b.size()) {
            add("outputs", a.size(), b.size());
        }
        for (int i = 0; i < Math.min(a.size(), b.size()); i++) {
            for (String field : List.of("type", "ref", "value")) {
                values("outputs[" + i + "]." + field, a.get(i).get(field), b.get(i).get(field));
            }
        }
    }

    private void values(String path, Object a, Object b) {
        if (a instanceof Map<?, ?> one && b instanceof Map<?, ?> other) {
            maps(path, one, other);
        } else if (a instanceof List<?> one && b instanceof List<?> other) {
            for (int i = 0; i < Math.max(one.size(), other.size()); i++) {
                values(path + "[" + i + "]", i < one.size() ? one.get(i) : null, i < other.size() ? other.get(i) : null);
            }
        } else if (!Objects.equals(a, b) && !(a instanceof Number one && b instanceof Number other
                && Math.abs(one.doubleValue() - other.doubleValue()) <= tolerance)) {
            add(path, a, b);
        }
    }

    private void maps(String path, Map<?, ?> a, Map<?, ?> b) {
        Set<String> names = new TreeSet<>();
        a.keySet().forEach(name -> names.add(String.valueOf(name)));
        b.keySet().forEach(name -> names.add(String.valueOf(name)));
        names.forEach(name -> values(path + "." + name, a.get(name), b.get(name)));
    }

    private void add(String path, Object a, Object b) {
        count++;
        if (differences.size() < Comparison.MAX_DIFFERENCES) {
            double delta = a instanceof Number one && b instanceof Number other
                    ? Math.abs(one.doubleValue() - other.doubleValue()) : Double.NaN;
            differences.add(new Difference(path.length() > MAX_PATH ? path.substring(0, MAX_PATH) : path, brief(a),
                    brief(b), Double.isFinite(delta) ? delta : null));
        }
    }

    /** A difference stays short, whatever is on the other side. */
    private static Object brief(Object value) {
        if (value instanceof List<?> list) {
            return "list of " + list.size();
        }
        return value instanceof Map<?, ?> map ? "object with " + map.size() : value;
    }
}
