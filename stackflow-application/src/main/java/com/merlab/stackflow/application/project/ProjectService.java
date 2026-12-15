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
package com.merlab.stackflow.application.project;

import com.merlab.stackflow.storage.entity.Projects;
import com.merlab.stackflow.storage.entity.Users;
import java.util.List;

/**
 * Projects (C4.2, {@code /projects}). Projects are private (decided with the user, 10.12.2026): the owner, the members
 * and an ADMIN see a project; only the owner and an ADMIN change or delete it.
 *
 * <p>In every method {@code username} is the logged-in user and {@code admin} tells whether the user has the role
 * ADMIN. A project the user may not see is answered like one that does not exist (404).</p>
 */
public interface ProjectService {

    /** The projects the user may see, ordered by id. */
    List<Projects> list(String username, boolean admin);

    /** @throws com.merlab.stackflow.domain.error.NotFoundException (404) if there is no such project for the user */
    Projects get(String username, boolean admin, long id);

    /** Whether {@link #get} would find it, for a caller that goes on without it (GSM4.2). */
    boolean isVisible(String username, boolean admin, long id);

    /**
     * Creates a project; the user becomes its owner. Two projects may have the same name.
     *
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) if the description is too long
     */
    Projects create(String username, String name, String description);

    /**
     * Replaces name and description; {@code null} as description removes it.
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException (404) if there is no such project for the user
     * @throws com.merlab.stackflow.domain.error.ForbiddenException (403) for a member who is not the owner
     */
    Projects update(String username, boolean admin, long id, String name, String description);

    /**
     * Deletes a project and its list of members.
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException (404) if there is no such project for the user
     * @throws com.merlab.stackflow.domain.error.ForbiddenException (403) for a member who is not the owner
     * @throws com.merlab.stackflow.domain.error.ConflictException (409) if the project still has signals
     */
    void delete(String username, boolean admin, long id);

    /**
     * The members of a project (C4.3), ordered by id; the owner is not one of them. Only for the owner and an ADMIN
     * (DISENO_REST_UNIFICADO Annex A.3).
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException (404) if there is no such project for the user
     * @throws com.merlab.stackflow.domain.error.ForbiddenException (403) for a member who is not the owner
     */
    List<Users> members(String username, boolean admin, long id);

    /**
     * Adds a member; from then on the user sees the project.
     *
     * @return the new member
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) if there is no such user
     * @throws com.merlab.stackflow.domain.error.ConflictException (409) if the user is the owner or already a member
     */
    Users addMember(String username, boolean admin, long id, long userId);

    /**
     * Removes a member; from then on the user no longer sees the project.
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException (404) if the user is not a member
     */
    void removeMember(String username, boolean admin, long id, long userId);
}
