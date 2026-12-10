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
package com.merlab.stackflow.application.config;

import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.config.ConfigProvider;
import com.merlab.stackflow.storage.entity.Config;
import java.util.List;

/**
 * The configuration of the server (C5.1): reading it ({@link ConfigProvider}) and changing the table {@code config}
 * (C5.2, {@code /admin/config}).
 */
public interface ConfigService extends ConfigProvider {

    /**
     * Reads the table {@code config} again. Called at start and after every change, so a change works without a restart.
     */
    void reload();

    /** All entries of the table {@code config}, ordered by key (C5.2). */
    List<Config> list();

    /**
     * Creates or replaces an entry of the table; it works at once (C5.2). A value for the same key in the environment or
     * in a properties file still wins.
     *
     * @param by   name of the user who does it, for the history (C5.3; also in {@link #delete})
     * @param type {@code STRING} if {@code null}
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) if the key is the name of a secret
     *         ({@link ConfigKeys#isSecret}) or the value does not fit into the column
     */
    Config save(String by, String key, String value, String type);

    /**
     * Deletes an entry of the table; then the default value counts again.
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException (404) if there is no such entry
     */
    void delete(String by, String key);
}
