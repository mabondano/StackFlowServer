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

/** Table {@code alert_rules} (I1.1, V019): when a metric crosses a threshold. */
@Entity
@Table(name = "alert_rules")
@NamedQueries({
    @NamedQuery(name = "AlertRules.findAll", query = "SELECT r FROM AlertRules r ORDER BY r.id"),
    @NamedQuery(name = "AlertRules.findByUser",
            query = "SELECT r FROM AlertRules r WHERE r.creatorId = :user ORDER BY r.id"),
    @NamedQuery(name = "AlertRules.findByStream",
            query = "SELECT r FROM AlertRules r WHERE r.streamId = :stream AND r.enabled = TRUE ORDER BY r.id"),
    @NamedQuery(name = "AlertRules.findOfServer",
            query = "SELECT r FROM AlertRules r WHERE r.streamId IS NULL AND r.enabled = TRUE ORDER BY r.id")})
public class AlertRules implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "name")
    private String name;

    /** {@code null} for a value of the server. */
    @Column(name = "stream_id")
    private Long streamId;

    @Column(name = "metric")
    private String metric;

    /** {@code GT}, {@code LT}, {@code RATE}, {@code CROSS_UP} or {@code CROSS_DOWN}. */
    @Column(name = "rule_condition")
    private String condition;

    @Column(name = "threshold")
    private double threshold;

    /** {@code INFO}, {@code WARNING} or {@code CRITICAL}. */
    @Column(name = "severity")
    private String severity;

    @Column(name = "cooldown_seconds")
    private int cooldownSeconds;

    @Column(name = "enabled")
    private boolean enabled;

    /** {@code BUY}, {@code SELL}, {@code REVIEW} or {@code null}; only a word, never an order. */
    @Column(name = "trigger_signal")
    private String signal;

    /** What an alert runs; {@code null} for nothing, also after it is deleted. */
    @Column(name = "scenario_id")
    private Long scenarioId;

    /** What an alert runs; {@code null} for nothing, also after it is deleted. */
    @Column(name = "use_case_id")
    private Long useCaseId;

    @Column(name = "creator_id", updatable = false)
    private Long creatorId;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    protected AlertRules() {
    }

    public AlertRules(Long creatorId) {
        this.creatorId = creatorId;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Long getStreamId() {
        return streamId;
    }

    public void setStreamId(Long streamId) {
        this.streamId = streamId;
    }

    public String getMetric() {
        return metric;
    }

    public void setMetric(String metric) {
        this.metric = metric;
    }

    public String getCondition() {
        return condition;
    }

    public void setCondition(String condition) {
        this.condition = condition;
    }

    public double getThreshold() {
        return threshold;
    }

    public void setThreshold(double threshold) {
        this.threshold = threshold;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public int getCooldownSeconds() {
        return cooldownSeconds;
    }

    public void setCooldownSeconds(int cooldownSeconds) {
        this.cooldownSeconds = cooldownSeconds;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Long getCreatorId() {
        return creatorId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public int hashCode() {
        return AlertRules.class.hashCode();
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof AlertRules one && id != null && id.equals(one.getId());
    }

    @Override
    public String toString() {
        return "AlertRules[id=" + id + "]";
    }

    public String getSignal() {
        return signal;
    }

    public void setSignal(String signal) {
        this.signal = signal;
    }

    public Long getScenarioId() {
        return scenarioId;
    }

    public void setScenarioId(Long scenarioId) {
        this.scenarioId = scenarioId;
    }

    public Long getUseCaseId() {
        return useCaseId;
    }

    public void setUseCaseId(Long useCaseId) {
        this.useCaseId = useCaseId;
    }
}
