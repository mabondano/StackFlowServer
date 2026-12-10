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
package com.merlab.stackflow.adapter.jakarta.user;

import com.merlab.stackflow.contract.common.ValueTypes;
import com.merlab.stackflow.contract.user.UserSettingDTO;
import com.merlab.stackflow.storage.entity.UserSettings;
import java.util.List;

/** {@link UserSettings} ↔ {@link UserSettingDTO} (C4.1). Pure Java (R8). */
public final class UserSettingMapper {

    private UserSettingMapper() {
    }

    /** A stored setting without type (possible in v1) is a STRING. */
    public static UserSettingDTO toDTO(UserSettings setting) {
        return new UserSettingDTO(setting.getKey(), setting.getValue(),
                setting.getType() == null ? ValueTypes.STRING : setting.getType(),
                setting.getUpdatedAt() == null ? null : setting.getUpdatedAt().toString());
    }

    public static List<UserSettingDTO> toDTOs(List<UserSettings> settings) {
        return settings.stream().map(UserSettingMapper::toDTO).toList();
    }

    /** The user is set by the service; {@code updatedAt} of a request is ignored. */
    public static List<UserSettings> toEntities(List<UserSettingDTO> settings) {
        return settings.stream()
                .map(setting -> new UserSettings(null, setting.key(), setting.value(), setting.type()))
                .toList();
    }
}
