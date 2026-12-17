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

/**
 * What a user decides about an alert rule.
 *
 * @param streamId  {@code null} is refused: the values of the server come with group K
 * @param metric    name of a metric, or {@code output}
 * @param condition {@code GT}, {@code LT}, {@code RATE}, {@code CROSS_UP} or {@code CROSS_DOWN}
 * @param signal     {@code BUY}, {@code SELL}, {@code REVIEW} or {@code null}; only a word, never an order
 * @param scenarioId an alert runs it with the data it has; {@code null} for none
 * @param useCaseId  an alert runs it; {@code null} for none
 */
public record AlertRuleContent(String name, Long streamId, String metric, String condition, double threshold,
        String severity, int cooldownSeconds, boolean enabled, String signal, Long scenarioId, Long useCaseId) {
}
