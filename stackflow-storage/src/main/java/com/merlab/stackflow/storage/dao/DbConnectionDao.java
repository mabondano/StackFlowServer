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

import com.merlab.stackflow.storage.entity.DbConnections;
import java.util.List;

/** The connections to external databases (F4.2). */
public interface DbConnectionDao {

    DbConnections findById(Long id);

    List<DbConnections> findAll();

    List<DbConnections> findByUser(Long userId);

    void save(DbConnections connection);

    void update(DbConnections connection);

    void delete(DbConnections connection);

    /** The connections hold the passwords of the user: they go with the user. */
    void deleteByUser(Long userId);
}
