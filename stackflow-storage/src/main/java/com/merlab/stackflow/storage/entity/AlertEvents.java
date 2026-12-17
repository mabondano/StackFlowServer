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
package com.merlab.stackflow.storage.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;

/** Table {@code alert_events} (I1.1, V019): a raised alert, with a copy of what the rule said. */
@Entity
@Table(name = "alert_events")
@NamedQueries({
    @NamedQuery(name = "AlertEvents.find", query = "SELECT a FROM AlertEvents a WHERE (:user IS NULL OR a.userId = :user) "
            + "AND (:state IS NULL OR a.state = :state) AND (:since IS NULL OR a.triggeredAt >= :since) ORDER BY a.id DESC"),
    @NamedQuery(name = "AlertEvents.count",
            query = "SELECT COUNT(a) FROM AlertEvents a WHERE (:user IS NULL OR a.userId = :user) "
            + "AND (:state IS NULL OR a.state = :state) AND (:since IS NULL OR a.triggeredAt >= :since)"),
    @NamedQuery(name = "AlertEvents.findAfter", query = "SELECT a FROM AlertEvents a "
            + "WHERE (:user IS NULL OR a.userId = :user) AND a.id > :after ORDER BY a.id"),
    @NamedQuery(name = "AlertEvents.lastId",
            query = "SELECT MAX(a.id) FROM AlertEvents a WHERE :user IS NULL OR a.userId = :user"),
    @NamedQuery(name = "AlertEvents.setActions", query = "UPDATE AlertEvents a SET a.scenarioJobId = :scenarioJob, "
            + "a.useCaseJobId = :useCaseJob, a.actionError = :error WHERE a.id = :id"),
    @NamedQuery(name = "AlertEvents.last", query = "SELECT MAX(a.triggeredAt) FROM AlertEvents a WHERE a.ruleId = :rule")})
public class AlertEvents implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    /** Whose rule it was. */
    @Column(name = "user_id", updatable = false)
    private Long userId;

    /** The rule may be deleted. */
    @Column(name = "rule_id", updatable = false)
    private Long ruleId;

    @Column(name = "rule_name", updatable = false)
    private String ruleName;

    /** The stream may be deleted. */
    @Column(name = "stream_id", updatable = false)
    private Long streamId;

    @Column(name = "window_index", updatable = false)
    private Long windowIndex;

    @Column(name = "metric", updatable = false)
    private String metric;

    @Column(name = "rule_condition", updatable = false)
    private String condition;

    @Column(name = "threshold", updatable = false)
    private Double threshold;

    @Column(name = "metric_value", updatable = false)
    private Double value;

    @Column(name = "severity", updatable = false)
    private String severity;

    @Column(name = "message", updatable = false)
    private String message;

    /** {@code OPEN} or {@code ACKNOWLEDGED}. */
    @Column(name = "state")
    private String state;

    @Column(name = "triggered_at", updatable = false)
    private Instant triggeredAt;

    @Column(name = "acknowledged_by")
    private Long acknowledgedBy;

    @Column(name = "acknowledged_at")
    private Instant acknowledgedAt;

    @Column(name = "trigger_signal", updatable = false)
    private String signal;

    /** Written by {@code AlertEvents.setActions}, so an acknowledgement at the same time keeps it. */
    @Column(name = "scenario_job_id", updatable = false)
    private String scenarioJobId;

    @Column(name = "use_case_job_id", updatable = false)
    private String useCaseJobId;

    /** Why something did not start. */
    @Column(name = "action_error", updatable = false)
    private String actionError;

    protected AlertEvents() {
    }

    public AlertEvents(Long userId, Long ruleId, String ruleName, Long streamId, Long windowIndex, String metric, String
            condition, Double threshold, Double value, String severity, String message, String signal,
            Instant triggeredAt) {
        this.userId = userId;
        this.ruleId = ruleId;
        this.ruleName = ruleName;
        this.streamId = streamId;
        this.windowIndex = windowIndex;
        this.metric = metric;
        this.condition = condition;
        this.threshold = threshold;
        this.value = value;
        this.severity = severity;
        this.message = message;
        this.signal = signal;
        this.triggeredAt = triggeredAt;
        this.state = "OPEN";
    }

    /** Of a Merlynix program, without a rule (N2.2); {@code ruleName} is the name of the program. */
    public static AlertEvents ofProgram(Long userId, String program, Long streamId, Long windowIndex, String signal,
            String message, Instant triggeredAt) {
        return new AlertEvents(userId, null, program, streamId, windowIndex, null, null, null, null, "INFO", message,
                signal, triggeredAt);
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getRuleId() {
        return ruleId;
    }

    public String getRuleName() {
        return ruleName;
    }

    public Long getStreamId() {
        return streamId;
    }

    public Long getWindowIndex() {
        return windowIndex;
    }

    public String getMetric() {
        return metric;
    }

    public String getCondition() {
        return condition;
    }

    public Double getThreshold() {
        return threshold;
    }

    public Double getValue() {
        return value;
    }

    public String getSeverity() {
        return severity;
    }

    public String getMessage() {
        return message;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public Instant getTriggeredAt() {
        return triggeredAt;
    }

    public Long getAcknowledgedBy() {
        return acknowledgedBy;
    }

    public void setAcknowledgedBy(Long acknowledgedBy) {
        this.acknowledgedBy = acknowledgedBy;
    }

    public Instant getAcknowledgedAt() {
        return acknowledgedAt;
    }

    public void setAcknowledgedAt(Instant acknowledgedAt) {
        this.acknowledgedAt = acknowledgedAt;
    }

    @Override
    public int hashCode() {
        return AlertEvents.class.hashCode();
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof AlertEvents one && id != null && id.equals(one.getId());
    }

    @Override
    public String toString() {
        return "AlertEvents[id=" + id + "]";
    }

    public String getSignal() {
        return signal;
    }

    public String getScenarioJobId() {
        return scenarioJobId;
    }

    public String getUseCaseJobId() {
        return useCaseJobId;
    }

    public String getActionError() {
        return actionError;
    }
}
