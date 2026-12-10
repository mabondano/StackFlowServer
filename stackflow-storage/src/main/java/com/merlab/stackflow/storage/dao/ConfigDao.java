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

import com.merlab.stackflow.storage.entity.Config;
import java.util.List;

/** Data access of {@link Config} (C5.1, changes in C5.2). */
public interface ConfigDao {

    /** All entries, ordered by key. */
    List<Config> findAll();

    /** The entry, or {@code null}. Upper and lower case count as the same key, as in the database. */
    Config findByKey(String key);

    /** Stores a new or changed entry; afterwards it has its {@code updatedAt}. */
    void save(Config entry);

    void delete(Config entry);
}
