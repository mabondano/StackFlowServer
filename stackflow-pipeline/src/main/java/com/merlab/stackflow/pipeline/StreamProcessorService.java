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
 * Calculates the streams (I1.3): every complete window runs the pipeline of the stream. The windows of one stream run one
 * after the other, several streams at the same time.
 */
public interface StreamProcessorService {

    /**
     * Starts with an empty window; the numbers of the windows go on.
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException (404) if there is no such stream for the user
     * @throws com.merlab.stackflow.domain.error.ForbiddenException (403) for somebody else's stream
     * @throws com.merlab.stackflow.domain.error.ConflictException (409) if it runs already, or something is missing
     */
    SavedStream start(String username, boolean admin, long id);

    /**
     * Ends it at once: a window that is being calculated and the points that wait are lost.
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException (404) if there is no such stream for the user
     * @throws com.merlab.stackflow.domain.error.ForbiddenException (403) for somebody else's stream
     * @throws com.merlab.stackflow.domain.error.ConflictException (409) if it does not run
     */
    SavedStream stop(String username, boolean admin, long id);

    /**
     * Takes points in this order and comes back at once, without the database. The caller has checked who asks, with
     * {@link StreamService#checkMaySend}.
     *
     * @param source where they come from; as the {@code sourceType} of the stream
     * @throws com.merlab.stackflow.domain.error.ConflictException (409) if the stream does not run, or takes its points from
     *         somewhere else
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) if a window of time gets a point without a
     *         timestamp; then none is taken
     */
    void accept(long id, String source, List<StreamPoint> points);

    /** At the start of the server: goes on with those that were running (DA-019). */
    void resume();

    /** Before the server ends: no stream calculates any more, and each one goes on with the next start. */
    void close();
}
