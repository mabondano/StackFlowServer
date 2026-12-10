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
package com.merlab.stackflow.adapter.jakarta.admin;

import com.merlab.stackflow.application.config.ConfigKeys;
import com.merlab.stackflow.contract.admin.ConfigEntryDTO;
import com.merlab.stackflow.contract.common.ValueTypes;
import com.merlab.stackflow.storage.entity.Config;
import java.util.List;

/** The entity {@link Config} → {@link ConfigEntryDTO} (C5.2). Pure Java (R8). */
public final class ConfigMapper {

    /** Shown instead of the value of a secret. */
    public static final String HIDDEN = "***";

    private ConfigMapper() {
    }

    /** The value of a secret (possible in old v1 rows) is hidden. */
    public static ConfigEntryDTO toDTO(Config entry) {
        boolean hide = entry.getValue() != null && ConfigKeys.isSecret(entry.getKey());
        return new ConfigEntryDTO(entry.getKey(), hide ? HIDDEN : entry.getValue(),
                entry.getType() == null ? ValueTypes.STRING : entry.getType(),
                entry.getUpdatedAt() == null ? null : entry.getUpdatedAt().toString());
    }

    public static List<ConfigEntryDTO> toDTOs(List<Config> entries) {
        return entries.stream().map(ConfigMapper::toDTO).toList();
    }
}
