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

import com.merlab.stackflow.storage.entity.Roles;
import java.util.List;

/** Data access of {@link Roles} (C2.1, translated from v1 {@code RoleDaoLocal}). */
public interface RoleDao {

    /** Stores a new role; the id is set afterwards. */
    void create(Roles role);

    /** Stores a role, new or existing. */
    void save(Roles role);

    /** Stores the changes of a role. */
    void update(Roles role);

    /** Deletes a role. */
    void delete(Roles role);

    /** The role, or {@code null}. */
    Roles findById(Long id);

    /** The role with this name, or {@code null}. */
    Roles findByName(String name);

    /** All roles, ordered by name. */
    List<Roles> findAll();
}
