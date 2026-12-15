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
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.stackflow.storage.dao.ArchiveDao;
import com.merlab.stackflow.storage.dao.ArchiveDao.Owner;
import com.merlab.stackflow.storage.entity.Archives;
import com.merlab.stackflow.storage.entity.Scenarios;
import com.merlab.stackflow.storage.entity.UseCases;
import com.merlab.stackflow.storage.entity.Users;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@link ArchiveDao} (G5.1) with the real database; every test is rolled back. */
@QuarkusTest
@TestTransaction
class ArchiveDaoTest {

    private static final Instant NOON = Instant.parse("2026-12-15T12:00:00Z");

    @Inject
    ArchiveDao dao;

    @Inject
    EntityManager em;

    private Users user;
    private Owner scenario;
    private Owner useCase;

    private void objects() {
        user = new Users(null, "archive-dao", "archive-dao@merlab.local", "hash");
        em.persist(user);
        Scenarios one = new Scenarios(user, "calm");
        em.persist(one);
        UseCases two = new UseCases(user);
        two.change("idea", null, null);
        em.persist(two);
        em.flush();
        scenario = Owner.scenario(one.getId());
        useCase = Owner.useCase(two.getId());
    }

    private Archives save(Owner owner, int version) {
        Archives archive = new Archives(owner.scenarioId(), owner.useCaseId(), version, "before a change",
                "{\"name\":\"v" + version + "\"}", 13, user.getId(), NOON);
        dao.save(archive);
        return archive;
    }

    @Test
    void everyObjectHasItsOwnVersions() {
        objects();
        assertEquals(0, dao.lastVersion(scenario));
        for (int version = 1; version <= 4; version++) {
            save(scenario, version);
        }
        Archives other = save(useCase, 1);
        em.clear();
        assertEquals("{\"name\":\"v1\"}", dao.findById(other.getId()).getContent());
        List<Archives> page = dao.find(scenario, 1, 2);
        assertEquals(List.of(3, 2), page.stream().map(Archives::getVersion).toList());
        assertNull(page.get(0).getContent(), "not in a list");
        assertEquals(user.getId() + " before a change 13 " + NOON, page.get(0).getUserId() + " "
                + page.get(0).getDescription() + " " + page.get(0).getSizeBytes() + " " + page.get(0).getCreatedAt());
        dao.prune(scenario, 2);
        assertEquals(List.of(2L, 1L, 4), List.of(dao.count(scenario), dao.count(useCase), dao.lastVersion(scenario)));
    }

    @Test
    void theyGoWithTheirObject() {
        objects();
        save(scenario, 1);
        Archives left = save(useCase, 1);
        em.clear();
        em.createNativeQuery("DELETE FROM scenarios WHERE id = ?1").setParameter(1, scenario.scenarioId()).executeUpdate();
        assertEquals(0, dao.count(scenario));
        assertEquals(1, dao.count(useCase));
        assertEquals(left, dao.findById(left.getId()));
    }

    @Test
    void aVersionIsThereOnce() {
        objects();
        save(scenario, 1);
        assertThrows(PersistenceException.class, () -> save(scenario, 1));
    }

    @Test
    void itBelongsToOneObject() {
        assertThrows(IllegalArgumentException.class, () -> new Owner(null, null));
        assertThrows(IllegalArgumentException.class, () -> new Owner(1L, 1L));
    }
}
