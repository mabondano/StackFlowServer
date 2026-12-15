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
package com.merlab.stackflow.storage.dao;

import com.merlab.stackflow.storage.entity.ScenarioRuns;
import com.merlab.stackflow.storage.entity.Scenarios;
import java.time.Instant;
import java.util.List;

/** Data access to the scenarios with their data list, and to their runs (GSM5.1). */
public interface ScenarioDao {

    /** @return {@code null} if there is none */
    Scenarios findById(long id);

    /** One change after the other. It must be the first statement of the transaction. */
    void lock(long id);

    /**
     * One page, ordered by id.
     *
     * @param userId the user who created them, or who sees their project; {@code null} for all
     */
    List<Scenarios> find(Long userId, int offset, int limit);

    long count(Long userId);

    /**
     * Ids of the scenarios with a reference run (GSM7.2), in order.
     *
     * @param userId as in {@link #find}
     */
    List<Long> findWithReference(Long userId, int limit);

    /** Inserts it with its data list; its id and the dates of the database are set afterwards. */
    void save(Scenarios scenario);

    /** Writes the changes; new data of the list has its id afterwards. */
    void update(Scenarios scenario);

    /** Its data list and its runs go too. */
    void delete(Scenarios scenario);

    /**
     * Whether an owner keeps the data in a scenario of the project.
     *
     * @param entityType {@code SIGNAL}, {@code DATASET} or {@code FILE}
     * @param owner      user name of the creator of that scenario; {@code null} for a scenario whose creator was deleted
     */
    boolean isKept(long projectId, String entityType, long entityId, String owner);

    /** Before a project is deleted: its scenarios stay, as drafts. */
    void leaveProject(long projectId);

    /** Before a user is deleted: the scenarios without a project go (P2); the others stay without a creator. */
    void deleteWithoutProject(long userId);

    /** @return {@code null} if there is none */
    ScenarioRuns findRun(long id);

    /** One page of the runs, the newest first. */
    List<ScenarioRuns> findRuns(long scenarioId, int offset, int limit);

    long countRuns(long scenarioId);

    /** The first statement of the transaction that ends a run. */
    void lockRun(long id);

    /**
     * Gives the final state of the job to its runs that are still {@code RUNNING}, with its error if it failed (GSM6.1).
     *
     * @param jobId the job; {@code null} for all. Nothing changes while the job runs.
     */
    void closeRuns(String jobId, Instant now);

    void save(ScenarioRuns run);

    void update(ScenarioRuns run);
}
