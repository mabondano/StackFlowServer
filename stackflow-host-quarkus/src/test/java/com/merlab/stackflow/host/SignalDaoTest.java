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
import com.merlab.stackflow.storage.dao.ProjectDao;
import com.merlab.stackflow.storage.dao.SignalDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.Projects;
import com.merlab.stackflow.storage.entity.Signals;
import com.merlab.stackflow.storage.entity.Users;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** F2.1: signals and their values, read page by page. */
@QuarkusTest
class SignalDaoTest {

    @Inject
    SignalDao signals;

    @Inject
    UserDao users;

    @Inject
    ProjectDao projects;

    @Inject
    EntityManager em;

    private Users user(String name) {
        Users user = new Users(null, name, name + "@merlab.local", "x".repeat(60));
        users.save(user);
        return user;
    }

    private long save(String username, int length) {
        List<Double> values = IntStream.range(0, length).mapToObj(i -> (double) i).toList();
        String ref = signals.save(username, new StackElement(ElementType.SIGNAL, null, values,
                Map.of("name", "ramp", "unit", "V")));
        return Long.parseLong(ref.substring("signal:".length()));
    }

    @Test
    @TestTransaction
    void aSignalIsFoundChangedAndDeleted() {
        Users owner = user("signal-owner");
        long id = save("signal-owner", 3);
        em.flush();
        em.clear();
        Signals signal = signals.findById(id);
        assertEquals("ramp", signal.getName());
        assertEquals(3, signal.getLength());
        assertEquals(owner, signal.getUser());
        assertTrue(Duration.between(signal.getCreatedAt(), Instant.now()).abs().toMinutes() < 2, "createdAt in UTC");
        assertEquals(List.of(signal), signals.findByUser(owner.getId()));
        assertTrue(signals.findAll().contains(signal));

        Projects project = new Projects("Audio filters", null, owner);
        projects.save(project);
        signal.setName("ramp 2");
        signal.setDescription("a test");
        signal.setProject(project);
        signals.update(signal);
        em.flush();
        em.clear();
        Signals stored = signals.findById(id);
        assertEquals("ramp 2", stored.getName());
        assertEquals("a test", stored.getDescription());
        assertEquals(project, stored.getProject());

        signals.delete(stored);
        em.flush();
        assertNull(signals.findById(id));
        assertEquals(List.of(), signals.values(id, 0, 10));
    }

    @Test
    @TestTransaction
    void aPageCrossesTheRowsOfSignalData() {
        user("signal-pages");
        long id = save("signal-pages", 70_000); // two rows: 65536 and 4464 values
        em.flush();
        em.clear();
        assertEquals(List.of(0.0, 1.0, 2.0), signals.values(id, 0, 3));
        assertEquals(List.of(65_534.0, 65_535.0, 65_536.0, 65_537.0), signals.values(id, 65_534, 4));
        assertEquals(List.of(69_998.0, 69_999.0), signals.values(id, 69_998, 10));
        assertEquals(List.of(), signals.values(id, 70_000, 10));
        assertEquals(70_000, signals.values(id, 0, 100_000).size());
    }
}
