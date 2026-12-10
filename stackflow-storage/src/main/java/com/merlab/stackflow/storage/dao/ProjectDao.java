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

import com.merlab.stackflow.storage.entity.Projects;
import java.util.List;

/** Data access of {@link Projects} (C4.2). */
public interface ProjectDao {

    /** The project, or {@code null}. */
    Projects findById(Long id);

    /** All projects, ordered by id. */
    List<Projects> findAll();

    /** The projects a user owns or is a member of, ordered by id. */
    List<Projects> findByOwnerOrMember(Long userId);

    /** Stores a new project; afterwards it has its id and {@code createdAt}. */
    void save(Projects project);

    /** Stores the changes of a project, its members included. */
    void update(Projects project);

    /** Deletes the project and its rows in {@code project_users}. */
    void delete(Projects project);

    /** How many projects a user owns. */
    long countByOwner(Long userId);

    /** {@code true} if signals belong to the project; then the database does not let it be deleted. */
    boolean hasSignals(Long projectId);

    /** Takes a user out of the members of all projects, before the user itself is deleted. */
    void removeMember(Long userId);
}
