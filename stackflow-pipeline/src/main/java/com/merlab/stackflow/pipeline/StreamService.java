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
package com.merlab.stackflow.pipeline;

import java.util.List;

/**
 * Streams and their results (I1.4). Who sees the project sees its streams; only the creator and an ADMIN change them.
 * Starting and stopping belongs to {@link StreamProcessorService}.
 *
 * <p>In every method {@code username} is the logged-in user and {@code admin} tells whether the user has the role ADMIN.
 * All with an id throw {@link com.merlab.stackflow.domain.error.NotFoundException} (404) if there is no such stream for
 * the user.</p>
 */
public interface StreamService {

    /** One page, ordered by id; an ADMIN gets all. */
    List<SavedStream> list(String username, boolean admin, int offset, int limit);

    long count(String username, boolean admin);

    SavedStream get(String username, boolean admin, long id);

    /**
     * @throws com.merlab.stackflow.domain.error.NotFoundException (404) if the user sees no such project
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) for a wrong configuration or version
     */
    SavedStream create(String username, boolean admin, StreamContent content);

    /**
     * Replaces everything the user decides.
     *
     * @throws com.merlab.stackflow.domain.error.ForbiddenException (403) for somebody else's stream
     * @throws com.merlab.stackflow.domain.error.ConflictException (409) while it runs
     */
    SavedStream update(String username, boolean admin, long id, StreamContent content);

    /**
     * Deletes it with its results; the owner of the project may do that, too.
     *
     * @throws com.merlab.stackflow.domain.error.ForbiddenException (403) for others
     * @throws com.merlab.stackflow.domain.error.ConflictException (409) while it runs
     */
    void delete(String username, boolean admin, long id);

    /**
     * Whether the user may send points to it.
     *
     * @throws com.merlab.stackflow.domain.error.ForbiddenException (403) for somebody else's stream
     */
    void checkMaySend(String username, boolean admin, long id);

    /** One page of the results, the newest first. */
    List<StreamResult> results(String username, boolean admin, long id, int offset, int limit);

    /** The results behind a window, the oldest first; {@code -1} for all that are stored. */
    List<StreamResult> resultsAfter(String username, boolean admin, long id, long windowIndex, int limit);

    long countResults(String username, boolean admin, long id);
}
