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
package com.merlab.stackflow.host;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.storage.dao.DatasetDao;
import com.merlab.stackflow.storage.dao.SignalDao;
import com.merlab.stackflow.storage.dao.SignalGroupDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.Datasets;
import com.merlab.stackflow.storage.entity.SignalGroups;
import com.merlab.stackflow.storage.entity.Signals;
import com.merlab.stackflow.storage.entity.Users;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** F2.2: datasets with their rows in blocks, and groups of signals. */
@QuarkusTest
class DatasetDaoTest {

    @Inject
    DatasetDao datasets;

    @Inject
    SignalGroupDao groups;

    @Inject
    SignalDao signals;

    @Inject
    UserDao users;

    @Inject
    EntityManager em;

    private Users user(String name) {
        Users user = new Users(null, name, name + "@merlab.local", "x".repeat(60));
        users.save(user);
        return user;
    }

    @Test
    @TestTransaction
    void aDatasetKeepsItsRowsInBlocks() {
        Users owner = user("dataset-owner");
        // 3 columns: 21845 rows in one block, so 30000 rows make two blocks
        List<List<Double>> rows = IntStream.range(0, 30_000).mapToObj(i -> List.of((double) i, i * 2.0, i * 3.0))
                .toList();
        Datasets dataset = new Datasets(owner, "ramps", "[\"x\",\"2x\",\"3x\"]", rows.size(), "CSV", "IMPORT");
        datasets.save(dataset, rows);
        assertTrue(dataset.getCreatedAt() != null);
        em.clear();

        Datasets stored = datasets.findById(dataset.getId());
        assertEquals("ramps", stored.getName());
        assertEquals(30_000, stored.getRowCount());
        assertEquals("CSV", stored.getFormat());
        assertEquals("IMPORT", stored.getOrigin());
        assertEquals(List.of(stored), datasets.findByUser(owner.getId()));
        assertTrue(datasets.findAll().contains(stored));
        assertEquals(List.of(List.of(0.0, 0.0, 0.0), List.of(1.0, 2.0, 3.0)), datasets.rows(stored.getId(), 3, 0, 2));
        assertEquals(List.of(List.of(21_844.0, 43_688.0, 65_532.0), List.of(21_845.0, 43_690.0, 65_535.0)),
                datasets.rows(stored.getId(), 3, 21_844, 2), "a page across two blocks");
        assertEquals(1, datasets.rows(stored.getId(), 3, 29_999, 10).size());
        assertEquals(30_000, datasets.rows(stored.getId(), 3, 0, 100_000).size());

        stored.setName("ramps 2");
        datasets.update(stored);
        datasets.keepWithoutOwner(owner.getId());
        em.flush();
        em.clear();
        assertEquals("ramps 2", datasets.findById(dataset.getId()).getName());
        assertNull(datasets.findById(dataset.getId()).getUser());
        datasets.delete(datasets.findById(dataset.getId()));
        em.flush();
        assertNull(datasets.findById(dataset.getId()));
        assertEquals(List.of(), datasets.rows(dataset.getId(), 3, 0, 10));
    }

    @Test
    @TestTransaction
    void aGroupHoldsSignalsAndLosesADeletedOne() {
        Users owner = user("group-owner");
        long left = save("group-owner");
        long right = save("group-owner");
        SignalGroups group = new SignalGroups(owner, "stereo take 1", "two channels");
        group.getSignals().add(signals.findById(left));
        group.getSignals().add(signals.findById(right));
        groups.save(group);
        em.flush();
        em.clear();

        SignalGroups stored = groups.findById(group.getId());
        assertEquals(List.of(left, right), stored.getSignals().stream().map(Signals::getId).toList());
        assertEquals(List.of(stored), groups.findByUser(owner.getId()));
        assertTrue(stored.getCreatedAt() != null);

        signals.delete(signals.findById(left));
        em.flush();
        em.clear();
        assertEquals(List.of(right), groups.findById(group.getId()).getSignals().stream().map(Signals::getId).toList());

        groups.deleteByUser(owner.getId());
        em.flush();
        assertNull(groups.findById(group.getId()));
        assertTrue(signals.findById(right) != null, "the signals stay");
    }

    private long save(String username) {
        String ref = signals.save(username, new StackElement(ElementType.SIGNAL, null, List.of(1.0, 2.0),
                Map.of("name", "channel")));
        return Long.parseLong(ref.substring("signal:".length()));
    }
}
