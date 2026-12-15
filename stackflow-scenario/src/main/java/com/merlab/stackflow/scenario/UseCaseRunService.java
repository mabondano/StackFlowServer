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

import java.util.List;

/**
 * The runs of the use cases (GSM11.3, DA-016). Who sees a use case sees its runs and may run it.
 *
 * <p>{@code username} is the user and {@code admin} tells whether the user has the role ADMIN. A use case of somebody else
 * is a {@link com.merlab.stackflow.domain.error.NotFoundException} (404).</p>
 */
public interface UseCaseRunService {

    /**
     * Before there is a job.
     *
     * @throws com.merlab.stackflow.domain.error.ConflictException (409) if something is missing; one detail for each
     */
    void check(String username, boolean admin, long id);

    /**
     * Checks again and records the run, with a copy of the steps. If the use case is not ready, the run has failed
     * already.
     */
    Started start(String username, boolean admin, long id, String jobId);

    /**
     * @param runId   {@code null} if the user sees no such use case
     * @param content what runs
     * @param refused why it does not run; otherwise {@code null}
     */
    record Started(Long runId, UseCaseContent content, UseCaseRunner.Failure refused) {
    }

    void stepStarted(long runId, int index);

    void stepCompleted(long runId, int index, UseCaseRunner.Result result);

    /** The run fails with it, and the steps that wait are left out. */
    void stepFailed(long runId, int index, UseCaseRunner.Failure failure, Long scenarioRunId);

    /** @return {@code false} if the run is gone, or was closed in the meantime */
    boolean complete(long runId);

    /** Closes the runs whose job has ended; {@code null} for the ones of all jobs. */
    void closeLeftBehind(String jobId);

    /** One page of the runs, the newest first. */
    List<SavedUseCaseRun> history(String username, boolean admin, long id, int offset, int limit);

    long countHistory(String username, boolean admin, long id);

    /** @throws com.merlab.stackflow.domain.error.NotFoundException (404) also if the use case has no such run */
    SavedUseCaseRun get(String username, boolean admin, long id, long runId);
}
