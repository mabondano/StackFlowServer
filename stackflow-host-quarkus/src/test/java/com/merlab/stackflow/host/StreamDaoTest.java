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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.merlab.stackflow.storage.dao.AlertDao;
import com.merlab.stackflow.storage.dao.StreamDao;
import com.merlab.stackflow.storage.entity.AlertEvents;
import com.merlab.stackflow.storage.entity.AlertRules;
import com.merlab.stackflow.storage.entity.Projects;
import com.merlab.stackflow.storage.entity.StreamResults;
import com.merlab.stackflow.storage.entity.Streams;
import com.merlab.stackflow.storage.entity.Users;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@link StreamDao} and {@link AlertDao} (I1.1) with the real database; every test is rolled back. */
@QuarkusTest
@TestTransaction
class StreamDaoTest {

    private static final Instant NOON = Instant.parse("2026-12-16T12:00:00.123Z");

    @Inject
    StreamDao dao;

    @Inject
    AlertDao alerts;

    @Inject
    EntityManager em;

    private Users owner;
    private Users member;
    private Projects project;

    private Streams stream() {
        owner = new Users(null, "stream-dao", "stream-dao@merlab.local", "hash");
        member = new Users(null, "stream-dao-member", "stream-dao-member@merlab.local", "hash");
        em.persist(owner);
        em.persist(member);
        project = new Projects();
        project.setName("stream-dao");
        project.setOwner(owner);
        project.getUsersList().add(member);
        em.persist(project);
        em.flush();
        Streams stream = new Streams(owner.getId(), "CREATED");
        stream.setName("EURUSD");
        stream.setSourceType("REST");
        stream.setWindowType("SLIDING");
        stream.setWindowUnit("COUNT");
        stream.setWindowSize(60);
        stream.setWindowSlide(1);
        stream.setProjectId(project.getId());
        stream.setPipelineVersion(1);
        stream.setRetentionDays(7);
        dao.save(stream);
        return stream;
    }

    private static StreamResults result(Streams stream, long index, Instant at) {
        StreamResults result = new StreamResults(stream.getId(), index, index, index + 60, 60, at);
        result.setMetricsJson("{\"mean\":1.5}");
        return result;
    }

    @Test
    void aStreamRemembersHowFarItIs() {
        Streams stream = stream();
        assertNotNull(stream.getCreatedAt());
        dao.lock(stream.getId());
        dao.saveResult(result(stream, 0, NOON), 60, 2);
        dao.saveResult(result(stream, 1, NOON.plusSeconds(1)), 61, 0);
        dao.addDropped(stream.getId(), 3);
        dao.setState(stream.getId(), "FAILED", "no version");
        em.flush();
        em.clear();
        Streams found = dao.findById(stream.getId());
        assertEquals(List.of(2L, 61L, 5L, "FAILED", "no version"), List.of(found.getNextWindow(), found.getNextPosition(),
                found.getDroppedPoints(), found.getState(), found.getErrorMessage()));
        assertEquals(List.of(1L), dao.findResults(stream.getId(), 0, 1).stream().map(StreamResults::getWindowIndex)
                .toList());
        assertEquals(NOON.plusSeconds(1), dao.findResults(stream.getId(), 0, 1).get(0).getProducedAt());
        assertEquals(2, dao.countResults(stream.getId()));
        assertEquals(List.of(found), dao.findByState("FAILED").stream().filter(found::equals).toList());
    }

    @Test
    void theMembersOfTheProjectSeeIt() {
        Streams stream = stream();
        assertEquals(List.of(stream), dao.find(owner.getId(), 0, 10));
        assertEquals(List.of(stream), dao.find(member.getId(), 0, 10));
        assertEquals(1, dao.count(member.getId()));
        assertEquals(0, dao.count(-1L));
    }

    @Test
    void oldResultsGo() {
        Streams stream = stream();
        dao.saveResult(result(stream, 0, NOON.minus(8, ChronoUnit.DAYS)), 60, 0);
        dao.saveResult(result(stream, 1, NOON.minus(6, ChronoUnit.DAYS)), 61, 0);
        em.flush();
        dao.deleteOldResults(NOON);
        assertEquals(1, dao.countResults(stream.getId()));
    }

    @Test
    void everythingGoesWithTheProjectButTheAlertsStay() {
        Streams stream = stream();
        dao.saveResult(result(stream, 0, NOON), 60, 0);
        AlertRules rule = new AlertRules(owner.getId());
        rule.setName("high");
        rule.setStreamId(stream.getId());
        rule.setMetric("mean");
        rule.setCondition("GT");
        rule.setThreshold(1);
        rule.setSeverity("INFO");
        rule.setEnabled(true);
        alerts.saveRule(rule);
        assertEquals(List.of(rule), alerts.findRulesOfStream(stream.getId()));
        assertEquals(List.of(rule), alerts.findRules(owner.getId()));
        assertNull(alerts.lastAlert(rule.getId()));
        AlertEvents alert = new AlertEvents(owner.getId(), rule.getId(), "high", stream.getId(), 0L, "mean", "GT", 1.0, 1.5,
                "INFO", "mean 1.5 > 1", null, NOON);
        alerts.saveAlert(alert);
        assertEquals(NOON, alerts.lastAlert(rule.getId()));
        em.flush();
        em.clear();
        em.createNativeQuery("DELETE FROM project_users WHERE project_id = ?1").setParameter(1, project.getId())
                .executeUpdate();
        em.createNativeQuery("DELETE FROM projects WHERE id = ?1").setParameter(1, project.getId()).executeUpdate();
        assertNull(dao.findById(stream.getId()));
        assertEquals(0, dao.countResults(stream.getId()));
        assertNull(alerts.findRule(rule.getId()));
        assertFalse(dao.saveResult(result(stream, 1, NOON), 61, 0)); // a window that was still running

        assertEquals(List.of(alert), alerts.findAlerts(owner.getId(), "OPEN", NOON, 0, 10));
        assertEquals(0, alerts.countAlerts(owner.getId(), null, NOON.plusMillis(1)));
        AlertEvents found = alerts.findAlert(alert.getId());
        found.setState("ACKNOWLEDGED");
        found.setAcknowledgedBy(owner.getId());
        found.setAcknowledgedAt(NOON);
        alerts.updateAlert(found);
        assertEquals(0, alerts.countAlerts(owner.getId(), "OPEN", null));
    }
}
