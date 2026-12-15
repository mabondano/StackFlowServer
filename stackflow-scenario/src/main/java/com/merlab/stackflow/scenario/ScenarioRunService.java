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

import com.merlab.stackflow.pipeline.PipelineRun;
import com.merlab.stackflow.pipeline.PipelineRunRequest;
import java.util.List;

/**
 * The runs of the scenarios (GSM6, DISENO_GSM §5 and §6). {@link ScenarioJobHandler} calculates; here is what is checked
 * before and what is stored.
 */
public interface ScenarioRunService {

    /** Whether the user can run it now; it never throws because of the scenario. */
    ScenarioReadiness check(String username, boolean admin, long scenarioId, Revision revision);

    /**
     * Before the job is created, for one scenario (GSM6.2).
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException (404) if there is none for the user
     * @throws com.merlab.stackflow.domain.error.ForbiddenException (403) if the user is no longer a member of the project
     * @throws com.merlab.stackflow.domain.error.ConflictException (409) if something is missing; one detail for each
     */
    void checkOne(String username, boolean admin, long scenarioId, Revision revision);

    /**
     * Before the job is created, for many scenarios (GSM6.2): what cannot run is left out.
     *
     * @throws com.merlab.stackflow.domain.error.ConflictException (409) if none can run; one detail for each
     */
    Batch checkMany(String username, boolean admin, ScenarioRunOrder order);

    /** The scenarios that run, in their order, and the others with the reason. */
    record Batch(List<Long> accepted, List<ScenarioReadiness> skipped) {
    }

    /**
     * The history of a scenario, one page, the newest first (GSM6.3). Who sees the scenario sees its runs.
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException (404) if there is no such scenario for the user
     */
    List<SavedRun> history(String username, boolean admin, long scenarioId, int offset, int limit);

    long countHistory(String username, boolean admin, long scenarioId);

    /**
     * Compares two runs of a scenario (GSM7.1). Who sees the scenario may do it.
     *
     * @param tolerance 0 or more
     * @throws com.merlab.stackflow.domain.error.NotFoundException (404) if the user sees no such scenario, or it has no
     *         such run
     * @throws com.merlab.stackflow.domain.error.ConflictException (409) if a run has no result
     */
    Comparison compare(String username, boolean admin, long scenarioId, long runA, long runB, double tolerance);

    /**
     * Compares with the reference of the scenario, for a run that the user has just made (GSM7.2).
     *
     * @throws com.merlab.stackflow.domain.error.ConflictException (409) if the scenario has no reference
     */
    Comparison compareToReference(long scenarioId, long runId, double tolerance);

    /**
     * The scenarios with a reference that the user sees, ordered by id (GSM7.2).
     *
     * @throws com.merlab.stackflow.domain.error.ConflictException (409) if there is none, or more than
     *         {@value ScenarioRunOrder#MAX_SCENARIOS}
     */
    List<Long> withReference(String username, boolean admin);

    /**
     * Checks again and stores the run as {@code RUNNING}. If the user sees the scenario but cannot run it, the run is
     * stored as {@code FAILED}; if the user does not see it, nothing is stored.
     */
    Started start(String username, boolean admin, long scenarioId, Revision revision, String jobId);

    /**
     * @param runId     {@code null} if nothing was stored
     * @param request   what to run; {@code null} if it cannot
     * @param readiness why
     */
    record Started(Long runId, PipelineRunRequest request, ScenarioReadiness readiness) {
    }

    /**
     * {@code RUNNING} → {@code COMPLETED}.
     *
     * @return {@code false} if it has already ended with its job, or was deleted with its scenario
     */
    boolean complete(long runId, PipelineRun run);

    /** {@code RUNNING} → {@code FAILED}; otherwise nothing changes. */
    void fail(long runId, String code, String message);

    /**
     * Runs that are still {@code RUNNING} although their job has ended get its final state: after a cancellation, a
     * timeout or a restart of the server.
     *
     * @param jobId the job; {@code null} for all
     */
    void closeLeftBehind(String jobId);
}
