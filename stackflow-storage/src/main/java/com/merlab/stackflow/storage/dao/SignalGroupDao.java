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

import com.merlab.stackflow.storage.entity.SignalGroups;
import java.util.List;

/** Groups of signals (F2.2). */
public interface SignalGroupDao {

    /** The group with its signals, or {@code null}. */
    SignalGroups findById(Long id);

    /** All groups, ordered by id. */
    List<SignalGroups> findAll();

    /** The groups of one user, ordered by id. */
    List<SignalGroups> findByUser(Long userId);

    /** Stores a new group; afterwards it has its id and {@code createdAt}. */
    void save(SignalGroups group);

    /** Stores the changes of name, description and members. */
    void update(SignalGroups group);

    /** Deletes the group; its signals stay. */
    void delete(SignalGroups group);

    /** Before a user is deleted: a group always has an owner, so the groups of the user go with the user. */
    void deleteByUser(Long userId);
}
