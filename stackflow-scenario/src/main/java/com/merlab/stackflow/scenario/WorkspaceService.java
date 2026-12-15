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
import java.util.Map;

/**
 * The workspaces of a user (GSM4.2, DISENO_GSM §3): which object is open and how the screen looks, never data or results.
 * They are personal: only their user and an ADMIN see and change them. Several may open the same object.
 *
 * <p>In every method {@code username} is the logged-in user and {@code admin} tells whether the user has the role ADMIN.
 * A workspace of somebody else is a {@link com.merlab.stackflow.domain.error.NotFoundException} (404).</p>
 */
public interface WorkspaceService {

    /** Largest state of the screen, in bytes of JSON. */
    int MAX_UI_STATE_BYTES = 262_144;

    /** The workspaces of the user, ordered by id; an ADMIN gets all. */
    List<SavedWorkspace> list(String username, boolean admin);

    SavedWorkspace get(String username, boolean admin, long id);

    /**
     * @param uiState free JSON of the frontend; may be {@code null}
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) if the user cannot open the object, or the
     *         state of the screen is too large
     */
    SavedWorkspace create(String username, boolean admin, String name, String objectType, long objectId,
            Map<String, Object> uiState);

    /**
     * Replaces everything. A workspace whose object is gone can still be changed, as long as it keeps that object.
     *
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) as in {@link #create}
     */
    SavedWorkspace update(String username, boolean admin, long id, String name, String objectType, long objectId,
            Map<String, Object> uiState);

    /** Deletes the workspace; the object stays. */
    void delete(String username, boolean admin, long id);
}
