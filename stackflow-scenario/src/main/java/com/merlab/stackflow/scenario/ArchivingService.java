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
package com.merlab.stackflow.scenario;

import com.merlab.stackflow.scenario.SavedArchive.Type;
import java.util.List;

/**
 * Old versions of scenarios and use cases (G5.2, DA-018). Every change keeps the state before it. Who sees the object sees
 * its versions; who may change it may go back.
 *
 * <p>{@code username} is the user and {@code admin} tells whether the user has the role ADMIN. What belongs to somebody else
 * is a {@link com.merlab.stackflow.domain.error.NotFoundException} (404).</p>
 */
public interface ArchivingService {

    /** One page, the newest first, without the content. */
    List<SavedArchive> list(String username, boolean admin, Type type, long entityId, int offset, int limit);

    long count(String username, boolean admin, Type type, long entityId);

    /** With its content. */
    SavedArchive get(String username, boolean admin, long id);

    /**
     * Gives the object its old content again. The state before is kept as a version, too, so this can be taken back. The
     * runs stay, and also the reference run of a scenario.
     *
     * @param reason may be {@code null}
     * @return the version and the one with the state before
     * @throws com.merlab.stackflow.domain.error.ForbiddenException        (403) if the user may not change it
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) if the old content does not fit any more,
     *         such as a signal that was deleted
     */
    Restored rollback(String username, boolean admin, long id, String reason);

    /** @param backup id of the state before; {@code null} if it was the same */
    record Restored(SavedArchive archive, Long backup) {
    }
}
