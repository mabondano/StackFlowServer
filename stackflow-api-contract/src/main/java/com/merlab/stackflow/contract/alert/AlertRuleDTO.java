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
package com.merlab.stackflow.contract.alert;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * A threshold rule ({@code /alert-rules}; new table {@code alert_rules}): when a metric crosses it, an
 * {@link AlertDTO} is raised.
 *
 * <p>The metric is one of the {@code metrics} of a stream's window results ({@code StreamResultDTO}) when
 * {@code streamId} is set, or {@code output}: the last number of the last output, such as a mean or the last
 * forecast price (DA-020). Without {@code streamId} it is a metric of the server, one of {@code GET /admin/metrics}, and
 * only for ADMIN (K1.4).
 * Conditions:</p>
 * <ul>
 *   <li>{@code GT}: value {@code > threshold};</li>
 *   <li>{@code LT}: value {@code < threshold};</li>
 *   <li>{@code RATE}: {@code |value - previous value| > threshold}, comparing with the previous window or
 *       reading; the threshold must not be negative ({@link NonNegativeRate});</li>
 *   <li>{@code CROSS_UP}: the previous value was at most the threshold and this one is above it;</li>
 *   <li>{@code CROSS_DOWN}: the previous value was at least the threshold and this one is below it.</li>
 * </ul>
 * <p>After an alert, the same rule stays quiet for {@code cooldownSeconds}, so a metric that stays high does not
 * raise one alert per window.</p>
 *
 * <p>Used in requests and responses. Example: {@code {"id":4,"name":"EURUSD volatility","streamId":3,
 * "metric":"volatility","condition":"GT","threshold":0.002,"severity":"WARNING","cooldownSeconds":300,
 * "enabled":true}}</p>
 *
 * @param id              rule id; {@code null} in a request
 * @param name            name, at most 150 characters
 * @param streamId        stream whose results are watched; {@code null} for a server metric
 * @param metric          metric name, at most 100 characters
 * @param condition       {@code GT}, {@code LT}, {@code RATE}, {@code CROSS_UP} or {@code CROSS_DOWN}
 * @param threshold       limit the metric is compared with
 * @param severity        {@code INFO}, {@code WARNING} or {@code CRITICAL}
 * @param cooldownSeconds quiet time after an alert, 0 to {@value #MAX_COOLDOWN_SECONDS}; optional,
 *                        {@value #DEFAULT_COOLDOWN_SECONDS} when missing
 * @param enabled         whether the rule is checked; optional, {@code true} when missing
 * @param signal          {@code BUY}, {@code SELL} or {@code REVIEW}, optional; every alert carries it
 * @param scenarioId      scenario that an alert runs; optional
 * @param useCaseId       use case that an alert runs; optional
 */
@NonNegativeRate
public record AlertRuleDTO(
        @Positive Long id,
        @NotBlank @Size(max = 150) String name,
        @Positive Long streamId,
        @NotBlank @Size(max = 100) String metric,
        @NotBlank @Pattern(regexp = CONDITION_PATTERN) String condition,
        @NotNull Double threshold,
        @NotBlank @Pattern(regexp = SEVERITY_PATTERN) String severity,
        @Min(0) @Max(MAX_COOLDOWN_SECONDS) Integer cooldownSeconds,
        Boolean enabled,
        @Pattern(regexp = SIGNAL_PATTERN) String signal,
        @Positive Long scenarioId,
        @Positive Long useCaseId) {

    /** Conditions of rules and alerts. */
    public static final String CONDITION_PATTERN = "GT|LT|RATE|CROSS_UP|CROSS_DOWN";

    /** Severities of rules and alerts. */
    public static final String SEVERITY_PATTERN = "INFO|WARNING|CRITICAL";

    /** What an alert may say (DA-020). It is only a word: the server never sends an order. */
    public static final String SIGNAL_PATTERN = "BUY|SELL|REVIEW";

    /** Quiet time when not given. */
    public static final int DEFAULT_COOLDOWN_SECONDS = 60;

    /** Longest quiet time: one day. */
    public static final int MAX_COOLDOWN_SECONDS = 86_400;

    /** A request body for a stream rule, with default cooldown, enabled. */
    public static AlertRuleDTO forStream(String name, long streamId, String metric, String condition,
            double threshold, String severity) {
        return new AlertRuleDTO(null, name, streamId, metric, condition, threshold, severity, null, null, null, null,
                null);
    }

    /** {@code cooldownSeconds}, or {@link #DEFAULT_COOLDOWN_SECONDS} when not given. */
    public int cooldownSecondsOrDefault() {
        return cooldownSeconds == null ? DEFAULT_COOLDOWN_SECONDS : cooldownSeconds;
    }

    /** {@code enabled}, or {@code true} when not given. */
    public boolean active() {
        return enabled == null || enabled;
    }
}
