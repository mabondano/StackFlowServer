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
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;

/**
 * Table {@code scenario_runs} (GSM5.1, DISENO_GSM §5): what ran and what came out. The job and the project are plain
 * values, so that a run stays readable without them.
 */
@Entity
@Table(name = "scenario_runs")
@NamedQueries({
    @NamedQuery(name = "ScenarioRuns.findByScenario",
            query = "SELECT r FROM ScenarioRuns r WHERE r.scenario.id = :scenario ORDER BY r.id DESC"),
    @NamedQuery(name = "ScenarioRuns.countByScenario",
            query = "SELECT COUNT(r) FROM ScenarioRuns r WHERE r.scenario.id = :scenario")})
public class ScenarioRuns implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "scenario_id", updatable = false)
    private Scenarios scenario;

    @Column(name = "job_id", updatable = false)
    private String jobId;

    /** Who ran it; {@code null} after the user was deleted. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", updatable = false)
    private Users user;

    @Column(name = "project_id")
    private Long projectId;

    @Column(name = "pipeline_version")
    private Integer pipelineVersion;

    /** {@code FIXED} or {@code LATEST}; {@code null} for a run of v1. */
    @Column(name = "revision")
    private String revision;

    /** {@code RUNNING}, {@code COMPLETED}, {@code FAILED} or {@code CANCELLED}. */
    @Column(name = "status")
    private String status;

    /** Text of v1; v2 does not write it. */
    @Column(name = "result", insertable = false, updatable = false, length = 65535)
    private String result;

    @Column(name = "steps_json", length = Integer.MAX_VALUE)
    private String stepsJson;

    @Column(name = "config_json", length = Integer.MAX_VALUE)
    private String configJson;

    @Column(name = "data_json", length = Integer.MAX_VALUE)
    private String dataJson;

    @Column(name = "outputs_json", length = Integer.MAX_VALUE)
    private String outputsJson;

    @Column(name = "metrics_json", length = Integer.MAX_VALUE)
    private String metricsJson;

    @Column(name = "error_code")
    private String errorCode;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "started_at", updatable = false)
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    public ScenarioRuns() {
    }

    /** A run that starts now. */
    public ScenarioRuns(Scenarios scenario, String jobId, Users user, Instant startedAt) {
        this.scenario = scenario;
        this.jobId = jobId;
        this.user = user;
        this.startedAt = startedAt;
        this.status = "RUNNING";
    }

    /** The program that runs. */
    public void setProgram(Long project, Integer version, String fixedOrLatest, String steps) {
        this.projectId = project;
        this.pipelineVersion = version;
        this.revision = fixedOrLatest;
        this.stepsJson = steps;
    }

    /** What it runs with. */
    public void setInputs(String config, String data) {
        this.configJson = config;
        this.dataJson = data;
    }

    public void complete(String outputs, String metrics, Instant now) {
        this.status = "COMPLETED";
        this.outputsJson = outputs;
        this.metricsJson = metrics;
        this.finishedAt = now;
    }

    /** @param end {@code FAILED} or {@code CANCELLED} */
    public void stop(String end, String code, String message, Instant now) {
        this.status = end;
        this.errorCode = code;
        this.errorMessage = message;
        this.finishedAt = now;
    }

    public Long getId() {
        return id;
    }

    public Scenarios getScenario() {
        return scenario;
    }

    public String getJobId() {
        return jobId;
    }

    public Users getUser() {
        return user;
    }

    public Long getProjectId() {
        return projectId;
    }

    public Integer getPipelineVersion() {
        return pipelineVersion;
    }

    public String getRevision() {
        return revision;
    }

    public String getStatus() {
        return status;
    }

    public String getResult() {
        return result;
    }

    public String getStepsJson() {
        return stepsJson;
    }

    public String getConfigJson() {
        return configJson;
    }

    public String getDataJson() {
        return dataJson;
    }

    public String getOutputsJson() {
        return outputsJson;
    }

    public String getMetricsJson() {
        return metricsJson;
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
