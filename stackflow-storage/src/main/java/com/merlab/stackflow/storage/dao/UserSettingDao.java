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

import com.merlab.stackflow.storage.entity.UserSettings;
import java.util.List;

/** Data access of {@link UserSettings} (C4.1). */
public interface UserSettingDao {

    /** The settings of one user, ordered by key. */
    List<UserSettings> findByUser(Long userId);

    /** Stores a new or changed setting; afterwards it has its id and {@code updatedAt}. */
    void save(UserSettings setting);

    /** Deletes all settings of a user, before the user itself is deleted. */
    void deleteByUser(Long userId);
}
