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

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Table {@code use_case_runs} (GSM11.1, V017): one run of a use case, with a copy of what ran and one result for each step.
 */
@Entity
@Table(name = "use_case_runs")
@NamedQueries({
    @NamedQuery(name = "UseCaseRuns.findByUseCase",
            query = "SELECT r FROM UseCaseRuns r WHERE r.useCase.id = :useCase ORDER BY r.id DESC"),
    @NamedQuery(name = "UseCaseRuns.countByUseCase",
            query = "SELECT COUNT(r) FROM UseCaseRuns r WHERE r.useCase.id = :useCase")})
public class UseCaseRuns implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "use_case_id", updatable = false)
    private UseCases useCase;

    @Column(name = "job_id", updatable = false)
    private String jobId;

    /** Who ran it; {@code null} after the user was deleted. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", updatable = false)
    private Users user;

    /** {@code RUNNING}, {@code COMPLETED}, {@code FAILED} or {@code CANCELLED}. */
    @Column(name = "status")
    private String status;

    /** Copy of the configuration. */
    @Column(name = "config_json", updatable = false, length = Integer.MAX_VALUE)
    private String configJson;

    /** Name of the step whose result is the one of the use case; {@code null} if it had no steps. */
    @Column(name = "output_step", updatable = false)
    private String outputStep;

    @Column(name = "error_code")
    private String errorCode;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "started_at", updatable = false)
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @OneToMany(mappedBy = "run", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<UseCaseRunSteps> steps = new ArrayList<>();

    public UseCaseRuns() {
    }

    /** A run that starts now. */
    public UseCaseRuns(UseCases useCase, String jobId, Users user, String configJson, String outputStep,
            Instant startedAt) {
        this.useCase = useCase;
        this.jobId = jobId;
        this.user = user;
        this.configJson = configJson;
        this.outputStep = outputStep;
        this.startedAt = startedAt;
        this.status = "RUNNING";
    }

    /**
     * Puts a step at the end; it waits for its turn.
     *
     * @param definition the step in JSON, as in {@code use_cases.steps_json}
     */
    public void addStep(String name, String definition) {
        steps.add(new UseCaseRunSteps(this, steps.size(), name, definition));
    }

    /** It has ended well. */
    public void complete(Instant now) {
        this.status = "COMPLETED";
        this.finishedAt = now;
    }

    /** It has failed; the steps that still wait are left out. */
    public void fail(String code, String message, Instant now) {
        this.status = "FAILED";
        this.errorCode = code;
        this.errorMessage = message;
        this.finishedAt = now;
        steps.forEach(UseCaseRunSteps::skipIfWaiting);
    }

    public Long getId() {
        return id;
    }

    public UseCases getUseCase() {
        return useCase;
    }

    public String getJobId() {
        return jobId;
    }

    public Users getUser() {
        return user;
    }

    public String getStatus() {
        return status;
    }

    public String getConfigJson() {
        return configJson;
    }

    public String getOutputStep() {
        return outputStep;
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

    /** In the order in which they run. */
    public List<UseCaseRunSteps> getSteps() {
        return steps;
    }
}
