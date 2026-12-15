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
 * Scenarios (GSM5.2, DISENO_GSM §4 and §8): a program with data and a configuration. Who sees the project sees its
 * scenarios; without a project only the creator and an ADMIN do. The creator and an ADMIN change them; the owner of the
 * project may delete all of them, and change those whose creator was deleted.
 *
 * <p>In every method {@code username} is the logged-in user and {@code admin} tells whether the user has the role ADMIN.
 * A scenario that the user may not see is a {@link com.merlab.stackflow.domain.error.NotFoundException} (404), one that
 * the user may not change a {@link com.merlab.stackflow.domain.error.ForbiddenException} (403).</p>
 */
public interface ScenarioManager {

    /** A change keeps the state before it (G5.2). */
    String CHANGE = "before a change";

    /** Most stored data in one scenario. */
    int MAX_DATA = 256;

    /** One page of what the user sees, ordered by id. */
    List<SavedScenario> list(String username, boolean admin, int offset, int limit);

    long count(String username, boolean admin);

    SavedScenario get(String username, boolean admin, long id);

    /** Whether {@link #get} would find it, for a caller that goes on without it. */
    boolean isVisible(String username, boolean admin, long id);

    /**
     * @throws com.merlab.stackflow.domain.error.NotFoundException (404) if there is no such project for the user
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) for a wrong version or configuration, or
     *         data that the scenario cannot use
     */
    SavedScenario create(String username, boolean admin, ScenarioContent content);

    /** Replaces everything. Data that was already in the scenario may stay, also if it is gone. Otherwise as create. */
    default SavedScenario update(String username, boolean admin, long id, ScenarioContent content) {
        return update(username, admin, id, content, CHANGE);
    }

    /**
     * As above.
     *
     * @param why what the version with the state before gets as its description
     */
    SavedScenario update(String username, boolean admin, long id, ScenarioContent content, String why);

    /**
     * Makes a run the reference ("golden") of its scenario (GSM7.2); a regression compares with it. Who changes the
     * scenario may do it.
     *
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) if the scenario has no such run
     * @throws com.merlab.stackflow.domain.error.ConflictException (409) if the run has no result
     */
    SavedScenario setReference(String username, boolean admin, long id, long runId);

    /** Deletes it with its runs; the data stays. */
    void delete(String username, boolean admin, long id);

    /**
     * Puts data on top of the rest.
     *
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) if the scenario cannot use it, or is full
     */
    SavedScenario.Data addData(String username, boolean admin, long id, ScenarioContent.Data data);

    /** Takes it off the list. @throws com.merlab.stackflow.domain.error.NotFoundException (404) if it is not there */
    void removeData(String username, boolean admin, long id, long dataId);
}
