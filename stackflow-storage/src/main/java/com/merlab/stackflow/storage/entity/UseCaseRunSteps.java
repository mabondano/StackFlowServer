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
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;

/** Table {@code use_case_run_steps} (GSM11.1, V017): one step of a run, and what came out. */
@Entity
@Table(name = "use_case_run_steps")
public class UseCaseRunSteps implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final String PENDING = "PENDING";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "run_id", updatable = false)
    private UseCaseRuns run;

    @Column(name = "position", updatable = false)
    private int position;

    @Column(name = "name", updatable = false)
    private String name;

    /** Copy of the step. */
    @Column(name = "step_json", updatable = false, length = Integer.MAX_VALUE)
    private String stepJson;

    /** {@code PENDING}, {@code RUNNING}, {@code COMPLETED}, {@code FAILED}, {@code SKIPPED} or {@code CANCELLED}. */
    @Column(name = "status")
    private String status;

    /** The run in the history of the scenario; no foreign key, because the scenario may be deleted. */
    @Column(name = "scenario_run_id")
    private Long scenarioRunId;

    @Column(name = "outputs_json", length = Integer.MAX_VALUE)
    private String outputsJson;

    @Column(name = "metrics_json", length = Integer.MAX_VALUE)
    private String metricsJson;

    /** References of what it has stored. */
    @Column(name = "saved_json", length = Integer.MAX_VALUE)
    private String savedJson;

    /** Only of a comparison. */
    @Column(name = "comparison_json", length = Integer.MAX_VALUE)
    private String comparisonJson;

    @Column(name = "error_code")
    private String errorCode;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    public UseCaseRunSteps() {
    }

    UseCaseRunSteps(UseCaseRuns run, int position, String name, String stepJson) {
        this.run = run;
        this.position = position;
        this.name = name;
        this.stepJson = stepJson;
        this.status = PENDING;
    }

    public void start(Instant now) {
        this.status = "RUNNING";
        this.startedAt = now;
    }

    /** What a calculation gave; all in JSON. */
    public void setResult(String outputs, String metrics, String saved) {
        this.outputsJson = outputs;
        this.metricsJson = metrics;
        this.savedJson = saved;
    }

    public void setComparison(String comparison) {
        this.comparisonJson = comparison;
    }

    public void setScenarioRunId(Long scenarioRunId) {
        this.scenarioRunId = scenarioRunId;
    }

    public void complete(Instant now) {
        this.status = "COMPLETED";
        this.finishedAt = now;
    }

    public void fail(String code, String message, Instant now) {
        this.status = "FAILED";
        this.errorCode = code;
        this.errorMessage = message;
        this.finishedAt = now;
    }

    void skipIfWaiting() {
        if (PENDING.equals(status)) {
            status = "SKIPPED";
        }
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getStepJson() {
        return stepJson;
    }

    public String getStatus() {
        return status;
    }

    public Long getScenarioRunId() {
        return scenarioRunId;
    }

    public String getOutputsJson() {
        return outputsJson;
    }

    public String getMetricsJson() {
        return metricsJson;
    }

    public String getSavedJson() {
        return savedJson;
    }

    public String getComparisonJson() {
        return comparisonJson;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }
}
