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
 * Use cases of MerLabCore (GSM8.2, DISENO_GSM §7): applications that use projects, scenarios and operations of their own.
 * Their steps say what runs, one after the other (DA-016). They are personal: only their user and an ADMIN see and change
 * them.
 *
 * <p>In every method {@code username} is the logged-in user and {@code admin} tells whether the user has the role ADMIN.
 * A use case of somebody else is a {@link com.merlab.stackflow.domain.error.NotFoundException} (404).</p>
 */
public interface UseCaseService {

    /** A change keeps the state before it (G5.2). */
    String CHANGE = "before a change";

    /** The use cases of the user, ordered by id; an ADMIN gets all. */
    List<SavedUseCase> list(String username, boolean admin);

    SavedUseCase get(String username, boolean admin, long id);

    /** Whether {@link #get} would find it, for a caller that goes on without it. */
    boolean isVisible(String username, boolean admin, long id);

    /**
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) if the user does not see a project or a
     *         scenario, or if a step is wrong; the detail names the reference or the step
     */
    SavedUseCase create(String username, boolean admin, UseCaseContent content);

    /**
     * Replaces everything. References and steps that were already there may stay, also if their object is gone.
     *
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) as in {@link #create}
     */
    default SavedUseCase update(String username, boolean admin, long id, UseCaseContent content) {
        return update(username, admin, id, content, CHANGE);
    }

    /**
     * As above.
     *
     * @param why what the version with the state before gets as its description
     */
    SavedUseCase update(String username, boolean admin, long id, UseCaseContent content, String why);

    /** Deletes the use case; its projects and scenarios stay. */
    void delete(String username, boolean admin, long id);
}
