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
package com.merlab.stackflow.pipeline;

import com.merlab.stackflow.domain.stack.StackElement;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** Compares the result of a window with a rule (I3.1). Pure Java (R8). */
public final class AlertRuleEvaluator {

    /** The name for the last number on top of the stack, such as a mean or the last forecast price (DA-020). */
    public static final String OUTPUT = "output";

    public static final String GREATER = "GT";
    public static final String LESS = "LT";
    public static final String RATE = "RATE";
    public static final String CROSS_UP = "CROSS_UP";
    public static final String CROSS_DOWN = "CROSS_DOWN";

    private AlertRuleEvaluator() {
    }

    /**
     * What a rule looks at.
     *
     * @param metric {@link #OUTPUT}, or the name of a metric
     * @param result may be {@code null}
     * @return {@code null} if the window has failed or has no such number
     */
    public static Double value(String metric, StreamResult result) {
        if (result == null || result.errorCode() != null) {
            return null;
        }
        Double value = OUTPUT.equals(metric) ? last(result.outputs()) : result.metrics().get(metric);
        return value == null || !Double.isFinite(value) ? null : value;
    }

    private static Double last(List<StackElement> outputs) {
        Object top = outputs.isEmpty() ? null : outputs.get(outputs.size() - 1).value();
        if (top instanceof List<?> list) {
            top = list.isEmpty() ? null : list.get(list.size() - 1);
        }
        return top instanceof Number number ? number.doubleValue() : null;
    }

    /** Whether the condition needs the number of the window before. */
    public static boolean looksBack(String condition) {
        return !GREATER.equals(condition) && !LESS.equals(condition);
    }

    /**
     * The number that crosses the threshold.
     *
     * @param condition {@link #GREATER}, {@link #LESS}, {@link #RATE}, {@link #CROSS_UP} or {@link #CROSS_DOWN}
     * @param value     of this window; {@code null} without one
     * @param previous  of the window before, {@code null} without one; see {@link #looksBack}
     * @return the value, or the size of the change for {@link #RATE}; {@code null} if nothing is crossed
     */
    public static Double crossed(String condition, double threshold, Double value, Double previous) {
        if (value == null) {
            return null;
        }
        return switch (condition) {
            case GREATER -> value > threshold ? value : null;
            case LESS -> value < threshold ? value : null;
            case RATE -> previous != null && Math.abs(value - previous) > threshold ? Math.abs(value - previous) : null;
            case CROSS_UP -> previous != null && previous <= threshold && value > threshold ? value : null;
            case CROSS_DOWN -> previous != null && previous >= threshold && value < threshold ? value : null;
            default -> throw new IllegalArgumentException("unknown condition: " + condition);
        };
    }

    /** Whether the rule still rests after its last alert; {@code null} if there was none. */
    public static boolean resting(Instant last, int cooldownSeconds, Instant now) {
        return last != null && Duration.between(last, now).compareTo(Duration.ofSeconds(cooldownSeconds)) < 0;
    }

    /** For people, such as {@code volatility 0.0031 > 0.002}. */
    public static String message(String metric, String condition, double threshold, double value) {
        return switch (condition) {
            case LESS -> metric + " " + value + " < " + threshold;
            case RATE -> metric + " changed by " + value + " > " + threshold;
            case CROSS_UP -> metric + " " + value + " crosses " + threshold + " upwards";
            case CROSS_DOWN -> metric + " " + value + " crosses " + threshold + " downwards";
            default -> metric + " " + value + " > " + threshold;
        };
    }
}
