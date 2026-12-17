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

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * A raised alert (new table {@code alert_events}): items of {@code GET /alerts?state=&from=} and each message of
 * {@code /ws/alerts}. Response only.
 *
 * <p>It copies what the rule said when it fired ({@code metric}, {@code condition}, {@code threshold},
 * {@code severity}), so a later change of the rule does not change past alerts. {@code PUT /alerts/{id}/ack}
 * acknowledges it (no body; acknowledging twice changes nothing) and returns it with {@code state=ACKNOWLEDGED}.
 * </p>
 *
 * <p>A line {@code alert} of a Merlynix program in a stream raises one too (N2.2). It has no rule, so {@code ruleId},
 * {@code metric}, {@code condition}, {@code threshold} and {@code value} are missing; it has {@code signal} and
 * {@code message}.</p>
 *
 * <p>Example: {@code {"id":77,"ruleId":4,"ruleName":"EURUSD volatility","streamId":3,"windowIndex":118,
 * "metric":"volatility","condition":"GT","threshold":0.002,"value":0.0031,"severity":"WARNING",
 * "message":"volatility 0.0031 > 0.002","state":"OPEN","triggeredAt":"2026-12-05T12:00:00.150Z"}}</p>
 *
 * @param id             alert id
 * @param ruleId         rule that fired; {@code null} for an alert of a Merlynix program
 * @param ruleName       its name when it fired, or the name of the program
 * @param streamId       stream, for stream rules; otherwise {@code null}
 * @param windowIndex    window whose result fired it, for stream rules; otherwise {@code null}
 * @param metric         metric name
 * @param condition      {@code GT}, {@code LT}, {@code RATE}, {@code CROSS_UP} or {@code CROSS_DOWN}
 * @param threshold      the rule's threshold
 * @param value          the value that crossed it (for {@code RATE}, the change)
 * @param severity       {@code INFO}, {@code WARNING} or {@code CRITICAL}
 * @param message        readable text, at most 500 characters
 * @param state          {@code OPEN} or {@code ACKNOWLEDGED}
 * @param triggeredAt    when it fired (ISO-8601)
 * @param acknowledgedBy user who acknowledged it; only when {@code ACKNOWLEDGED}
 * @param acknowledgedAt when (ISO-8601); only when {@code ACKNOWLEDGED}
 * @param signal         {@code BUY}, {@code SELL} or {@code REVIEW} if the rule has one; only a word, never an order
 * @param scenarioJobId  job of the scenario it has started
 * @param useCaseJobId   job of the use case it has started
 * @param actionError    why something did not start
 */
public record AlertDTO(
        @NotNull @Positive Long id,
        @Positive Long ruleId,
        @NotBlank String ruleName,
        @Positive Long streamId,
        @PositiveOrZero Long windowIndex,
        String metric,
        @Pattern(regexp = AlertRuleDTO.CONDITION_PATTERN) String condition,
        Double threshold,
        Double value,
        @NotBlank @Pattern(regexp = AlertRuleDTO.SEVERITY_PATTERN) String severity,
        @Size(max = 500) String message,
        @NotBlank @Pattern(regexp = "OPEN|ACKNOWLEDGED") String state,
        @NotBlank String triggeredAt,
        @Positive Long acknowledgedBy,
        String acknowledgedAt,
        @Pattern(regexp = AlertRuleDTO.SIGNAL_PATTERN) String signal,
        String scenarioJobId,
        String useCaseJobId,
        String actionError) {

    /** Whether someone acknowledged it. */
    public boolean acknowledged() {
        return "ACKNOWLEDGED".equals(state);
    }
}
