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
package com.merlab.stackflow.adapter.jakarta.archive;

import com.merlab.stackflow.contract.archive.ArchiveDTO;
import com.merlab.stackflow.contract.archive.RollbackDTO;
import com.merlab.stackflow.scenario.ArchivingService.Restored;
import com.merlab.stackflow.scenario.SavedArchive;
import java.time.Instant;

/** {@code /archives} (G5.3). Pure Java (R8). */
public final class ArchiveMapper {

    private ArchiveMapper() {
    }

    public static ArchiveDTO toDTO(SavedArchive archive) {
        return new ArchiveDTO(archive.id(), archive.type().name(), archive.entityId(), archive.version(),
                archive.description(), archive.content(), archive.sizeBytes(), archive.createdBy(),
                archive.createdAt().toString());
    }

    public static RollbackDTO toDTO(Restored restored, String reason, Instant now) {
        SavedArchive archive = restored.archive();
        return new RollbackDTO(reason, archive.id(), archive.type().name(), archive.entityId(), restored.backup(),
                now.toString());
    }
}
