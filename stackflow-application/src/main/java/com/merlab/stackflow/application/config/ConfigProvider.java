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

import java.util.Optional;

/**
 * The one way to read a setting of the server (C5.1, rule R6). The first place that has the key wins:
 *
 * <ol>
 *   <li>environment variables, system properties, {@code config/stackflow.local.properties} and
 *       {@code application.properties} (MicroProfile Config);</li>
 *   <li>the table {@code config} of the database;</li>
 *   <li>the default value in {@link ConfigKeys}.</li>
 * </ol>
 *
 * <p>An empty value counts as missing. Reading never waits for the database (the table is kept in memory), so filters
 * may use it too.</p>
 */
public interface ConfigProvider {

    /** The value, or empty if no place has the key. */
    Optional<String> find(String key);

    /**
     * The value of a key that must have one.
     *
     * @throws IllegalStateException if no place has the key; the message names it
     */
    String get(String key);
}
