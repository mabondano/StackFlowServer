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
package com.merlab.stackflow.registry.plugin;

import com.merlab.stackflow.storage.entity.Plugins;
import java.util.List;

/** Registers and loads plugins (L1.3). Only a jar with the checksum that an ADMIN has approved is ever loaded. */
public interface PluginManagerService {

    /** All, ordered by id. */
    List<Plugins> list();

    /**
     * Approves an uploaded jar and keeps a copy of it. No code of the plugin runs, except with {@code enable}.
     *
     * @param fileId from {@code POST /files}
     * @param sha256 the checksum the ADMIN expects
     * @param enable as {@link #enable} afterwards
     * @throws com.merlab.stackflow.domain.error.ConflictException if the file has another checksum, or there is already a
     *         plugin with this name
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException if the file is no plugin
     */
    Plugins register(String username, String fileId, String sha256, boolean enable);

    /** Loads it, now and at each start. If that does not work, it is {@code FAILED} and says why. */
    Plugins enable(String username, long id);

    /** Its operations and formats are gone at once. */
    Plugins disable(String username, long id);

    /** Disables it and forgets it, together with the copy of its jar. */
    void delete(String username, long id);

    /** At the start of the server: loads what was enabled. A plugin that does not work never stops the server. */
    void loadEnabled();
}
