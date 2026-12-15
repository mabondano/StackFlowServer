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

import com.merlab.stackflow.storage.entity.StreamResults;
import com.merlab.stackflow.storage.entity.Streams;
import java.time.Instant;
import java.util.List;

/** Streams and the results of their windows (I1.1). */
public interface StreamDao {

    Streams findById(long id);

    /** Locks the row until the end of the transaction; call it before anything is read. */
    void lock(long id);

    /**
     * Locks all streams of a project, before it is deleted: one may be storing a result now. Call it before anything is
     * read, or MariaDB refuses the rest.
     */
    void lockOfProject(long projectId);

    /** As {@link #lockOfProject}, for the user who created them. */
    void lockOfCreator(long userId);

    /**
     * One page, ordered by id.
     *
     * @param userId who created it or sees its project; {@code null} for all
     */
    List<Streams> find(Long userId, int offset, int limit);

    /** @param userId as in {@link #find} */
    long count(Long userId);

    List<Streams> findByState(String state);

    void save(Streams stream);

    void update(Streams stream);

    void delete(Streams stream);

    /** @param error why it has failed; {@code null} otherwise */
    void setState(long id, String state, String error);

    /**
     * Stores a result and how far the stream is; nothing happens if the stream is gone.
     *
     * @param nextPosition number of the next point, for windows of points
     * @param dropped      points lost since the last call
     * @return {@code false} if the stream is gone
     */
    boolean saveResult(StreamResults result, long nextPosition, long dropped);

    /** Points lost without any window. */
    void addDropped(long id, long dropped);

    /** One page, the newest first. */
    List<StreamResults> findResults(long streamId, int offset, int limit);

    /** The results behind a window, the oldest first. */
    List<StreamResults> findResultsAfter(long streamId, long windowIndex, int limit);

    long countResults(long streamId);

    /**
     * Deletes the results that are older than the days their stream keeps them.
     *
     * @return how many
     */
    int deleteOldResults(Instant now);
}
