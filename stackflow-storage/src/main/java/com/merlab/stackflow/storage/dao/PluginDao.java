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

import com.merlab.stackflow.storage.entity.Plugins;
import java.util.List;

/** Data access of {@link Plugins} (L1.2). */
public interface PluginDao {

    /** All, ordered by id. */
    List<Plugins> findAll();

    /** The plugin, or {@code null}. */
    Plugins findById(long id);

    /** The plugin, or {@code null}. */
    Plugins findByName(String name);

    /** Stores a new one; afterwards it has its id and {@code registeredAt}. */
    void save(Plugins plugin);

    /** Stores its state. */
    void update(Plugins plugin);

    void delete(Plugins plugin);
}
