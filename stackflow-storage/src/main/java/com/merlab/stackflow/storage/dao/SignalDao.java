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

import com.merlab.stackflow.ports.SignalStore;
import com.merlab.stackflow.storage.entity.Signals;
import java.util.List;

/** Data access of {@code Signals} and {@code SignalData}: what {@code save} needs (E5.15). Reading follows in F2.1. */
public interface SignalDao extends SignalStore {

    /** Before a user is deleted: the signals stay, without an owner, like the jobs. */
    void keepWithoutOwner(Long userId);

    /** The signal without its values, or {@code null} (F2.1). */
    Signals findById(Long id);

    /** All signals, ordered by id. */
    List<Signals> findAll();

    /** The signals of one user, ordered by id. */
    List<Signals> findByUser(Long userId);

    /** Stores the changes of name, description, project and meta. */
    void update(Signals signal);

    /** Deletes the signal and its values; the groups lose it. */
    void delete(Signals signal);

    /**
     * Values of a signal, from {@code offset} on, at most {@code limit}. Reads only the rows of {@code signal_data}
     * that hold them (65536 values each), found by their ids, so a page of a long signal stays small in memory.
     */
    List<Double> values(Long signalId, long offset, int limit);
}
