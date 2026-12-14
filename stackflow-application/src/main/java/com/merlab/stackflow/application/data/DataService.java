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
package com.merlab.stackflow.application.data;

import com.merlab.stackflow.storage.entity.Datasets;
import com.merlab.stackflow.storage.entity.SignalGroups;
import com.merlab.stackflow.storage.entity.Signals;
import java.util.List;
import java.util.Map;

/**
 * Signals, groups of signals and datasets of a user (F2.4). The owner and an ADMIN see and change them; for anybody
 * else they do not exist (404). Groups come back with their signals loaded.
 */
public interface DataService {

    /** The signals of the user; an ADMIN gets all. */
    List<Signals> signals(String username, boolean admin);

    Signals signal(String username, boolean admin, long id);

    /**
     * A new signal without values; its values come from an import or from the stack.
     *
     * @param meta extra information; {@code unit} and {@code sampleRate} are kept in it
     */
    Signals createSignal(String username, boolean admin, String name, String description, Long projectId,
            Map<String, Object> meta);

    /** Replaces name, description, project and meta; the values stay. */
    Signals updateSignal(String username, boolean admin, long id, String name, String description, Long projectId,
            Map<String, Object> meta);

    void deleteSignal(String username, boolean admin, long id);

    /** Values from {@code offset} on, at most {@code limit}. */
    List<Double> values(String username, boolean admin, long id, long offset, int limit);

    List<SignalGroups> groups(String username, boolean admin);

    SignalGroups group(String username, boolean admin, long id);

    SignalGroups createGroup(String username, String name, String description);

    SignalGroups updateGroup(String username, boolean admin, long id, String name, String description);

    void deleteGroup(String username, boolean admin, long id);

    /** Adds a signal the user may see; nothing changes if it is there already. */
    SignalGroups addSignal(String username, boolean admin, long id, long signalId);

    /** @throws com.merlab.stackflow.domain.error.NotFoundException if the signal is not in the group */
    SignalGroups removeSignal(String username, boolean admin, long id, long signalId);

    List<Datasets> datasets(String username, boolean admin);

    Datasets dataset(String username, boolean admin, long id);

    Datasets renameDataset(String username, boolean admin, long id, String name);

    void deleteDataset(String username, boolean admin, long id);

    /** Rows from {@code offset} on, at most {@code limit}. */
    List<List<Double>> rows(String username, boolean admin, long id, long offset, int limit);
}
