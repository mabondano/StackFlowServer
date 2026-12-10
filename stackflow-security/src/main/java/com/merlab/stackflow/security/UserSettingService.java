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
package com.merlab.stackflow.security;

import com.merlab.stackflow.storage.entity.UserSettings;
import java.util.List;

/** Personal settings of the logged-in user (C4.1, {@code /users/me/settings}). */
public interface UserSettingService {

    /** The settings of a user, ordered by key; possibly none. */
    List<UserSettings> list(String username);

    /**
     * Creates or replaces each given key; the other settings of the user stay as they are. If a key is given twice, the
     * last one counts.
     *
     * @param changes key, value and type of each setting; the user is the one named here
     * @return all settings of the user afterwards
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) if a value does not fit into the column
     */
    List<UserSettings> save(String username, List<UserSettings> changes);
}
