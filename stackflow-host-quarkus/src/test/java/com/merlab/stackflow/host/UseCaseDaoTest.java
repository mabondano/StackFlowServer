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

import com.merlab.stackflow.storage.dao.UseCaseDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.UseCaseRuns;
import com.merlab.stackflow.storage.entity.UseCases;
import com.merlab.stackflow.storage.entity.Users;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@code UseCaseDaoBean} (GSM8.1, steps GSM10.1, runs GSM11.1) on stackflowdb_test; every test is rolled back. */
@QuarkusTest
class UseCaseDaoTest {

    @Inject
    UseCaseDao useCases;

    @Inject
    UserDao users;

    @Inject
    EntityManager em;

    private Users user(String name) {
        Users user = new Users(null, name, name + "@merlab.local", "x".repeat(60));
        users.save(user);
        return user;
    }

    /** With a project and two scenarios that do not exist. */
    private UseCases useCase(Users user, String name) {
        UseCases useCase = new UseCases(user);
        useCase.change(name, "Two markets", "[{\"name\":\"Compare\"}]");
        useCase.addReference("SCENARIO", 900_006, "calm");
        useCase.addReference("PROJECT", 900_004, null);
        useCase.addReference("SCENARIO", 900_005, "wild");
        useCases.save(useCase);
        return useCase;
    }

    private void clear() {
        em.flush();
        em.clear();
    }

    private static List<String> references(UseCases useCase) {
        return useCase.getReferences().stream()
                .map(one -> one.getObjectType() + " " + one.getObjectId() + " " + one.getRole()).toList();
    }

    private long rows(long useCase) {
        return ((Number) em.createNativeQuery("SELECT COUNT(*) FROM use_case_references WHERE use_case_id = ?1")
                .setParameter(1, useCase).getSingleResult()).longValue();
    }

    @Test
    @TestTransaction
    void itIsStoredChangedAndDeleted() {
        Users owner = user("usecase-owner");
        UseCases first = useCase(owner, "EURUSD");
        UseCases second = useCase(owner, "Voices");
        useCase(user("usecase-other"), "Other");
        assertTrue(Duration.between(first.getCreatedAt(), Instant.now()).abs().toMinutes() < 2, "createdAt in UTC");
        assertEquals(first.getCreatedAt(), first.getUpdatedAt());
        clear();

        assertEquals(List.of(first, second), useCases.findByUser(owner.getId()));
        assertTrue(useCases.findAll().size() >= 3);
        useCases.lock(first.getId());
        UseCases stored = useCases.findById(first.getId());
        assertEquals(List.of("SCENARIO 900006 calm", "PROJECT 900004 null", "SCENARIO 900005 wild"), references(stored));
        assertEquals("EURUSD|Two markets|[{\"name\":\"Compare\"}]", stored.getName() + "|" + stored.getDescription() + "|"
                + stored.getOperationsJson());

        Instant later = first.getCreatedAt().plusSeconds(60);
        stored.change("EURUSD 2", null, null);
        stored.setUpdatedAt(later);
        stored.getReferences().clear();
        stored.addReference("PROJECT", 900_004, "indicators");
        useCases.update(stored);
        clear();
        UseCases changed = useCases.findById(first.getId());
        assertEquals("EURUSD 2|null|null", changed.getName() + "|" + changed.getDescription() + "|"
                + changed.getOperationsJson());
        assertEquals(List.of("PROJECT 900004 indicators"), references(changed));
        assertEquals(1, rows(first.getId()));
        assertEquals(first.getCreatedAt(), changed.getCreatedAt());
        assertEquals(later, changed.getUpdatedAt());

        useCases.delete(changed);
        clear();
        assertNull(useCases.findById(first.getId()));
        assertEquals(0, rows(first.getId()));
    }

    @Test
    @TestTransaction
    void theStepsAreStoredToo() {
        UseCases useCase = useCase(user("usecase-owner"), "EURUSD");
        clear();
        UseCases stored = useCases.findById(useCase.getId());
        assertEquals("null|null|null", steps(stored), "a use case of GSM8 has none");
        stored.changeSteps("{\"k\":3}", "[{\"name\":\"fast\"}]", "fast");
        useCases.update(stored);
        clear();
        assertEquals("{\"k\":3}|[{\"name\":\"fast\"}]|fast", steps(useCases.findById(useCase.getId())));
    }

    private static String steps(UseCases useCase) {
        return useCase.getConfigJson() + "|" + useCase.getStepsJson() + "|" + useCase.getOutputStep();
    }

    /** Three steps: one is done, one runs and one waits. */
    private UseCaseRuns run(UseCases useCase, String job, String jobStatus, Instant now) {
        em.createNativeQuery("INSERT INTO job_queue (id, type, status, error_code, error_message) VALUES (?1, 'TEST_ECHO',"
                + " ?2, IF(?2 = 'FAILED', 'SERVER_RESTART', NULL), IF(?2 = 'FAILED', 'restarted', NULL))")
                .setParameter(1, job).setParameter(2, jobStatus).executeUpdate();
        UseCaseRuns run = new UseCaseRuns(useCase, job, useCase.getUser(), "{\"k\":3}", "two", now);
        for (String name : List.of("one", "two", "three")) {
            run.addStep(name, "{\"name\":\"" + name + "\"}");
        }
        run.getSteps().get(0).start(now);
        run.getSteps().get(0).setResult("[1]", "{}", "[\"signal:1\"]");
        run.getSteps().get(0).setScenarioRunId(900_001L);
        run.getSteps().get(0).complete(now);
        run.getSteps().get(1).start(now);
        useCases.save(run);
        return run;
    }

    private String states(UseCaseRuns run) {
        UseCaseRuns stored = useCases.findRun(run.getId());
        return stored.getStatus() + " " + stored.getErrorCode() + " " + stored.getSteps().stream()
                .map(step -> step.getName() + " " + step.getStatus() + " " + step.getErrorCode()).toList();
    }

    @Test
    @TestTransaction
    void aRunIsStoredStepByStep() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        UseCases useCase = useCase(user("usecase-owner"), "EURUSD");
        UseCaseRuns first = run(useCase, "gsm11-1", "PROCESSING", now);
        UseCaseRuns second = run(useCase, "gsm11-2", "PROCESSING", now);
        clear();
        assertEquals(2, useCases.countRuns(useCase.getId()));
        assertEquals(List.of(second.getId(), first.getId()),
                useCases.findRuns(useCase.getId(), 0, 5).stream().map(UseCaseRuns::getId).toList());
        assertEquals(1, useCases.findRuns(useCase.getId(), 1, 5).size());

        useCases.lockRun(first.getId());
        UseCaseRuns stored = useCases.findRun(first.getId());
        assertEquals("[1]|{}|[\"signal:1\"]|900001|{\"k\":3}|two", stored.getSteps().get(0).getOutputsJson() + "|"
                + stored.getSteps().get(0).getMetricsJson() + "|" + stored.getSteps().get(0).getSavedJson() + "|"
                + stored.getSteps().get(0).getScenarioRunId() + "|" + stored.getConfigJson() + "|"
                + stored.getOutputStep());
        stored.getSteps().get(1).fail("CONFLICT", "no", now);
        stored.fail("CONFLICT", "two: no", now);
        useCases.update(stored);
        clear();
        assertEquals("FAILED CONFLICT [one COMPLETED null, two FAILED CONFLICT, three SKIPPED null]", states(first));
        assertEquals(now, useCases.findRun(first.getId()).getFinishedAt());
        clear();

        useCases.delete(useCases.findById(useCase.getId()));
        clear();
        assertNull(useCases.findRun(first.getId()));
    }

    @Test
    @TestTransaction
    void theEndOfTheJobClosesItsRuns() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        UseCases useCase = useCase(user("usecase-owner"), "EURUSD");
        UseCaseRuns running = run(useCase, "gsm11-1", "PROCESSING", now);
        UseCaseRuns cancelled = run(useCase, "gsm11-2", "CANCELLED", now);
        UseCaseRuns failed = run(useCase, "gsm11-3", "FAILED", now);
        useCases.closeRuns("gsm11-2", now);
        clear();
        assertEquals("CANCELLED null [one COMPLETED null, two CANCELLED null, three SKIPPED null]", states(cancelled));
        assertEquals("RUNNING null [one COMPLETED null, two RUNNING null, three PENDING null]", states(failed));
        useCases.closeRuns(null, now);
        clear();
        assertEquals("FAILED SERVER_RESTART [one COMPLETED null, two FAILED SERVER_RESTART, three SKIPPED null]",
                states(failed));
        assertEquals("RUNNING null [one COMPLETED null, two RUNNING null, three PENDING null]", states(running));
    }

    /** P2. */
    @Test
    @TestTransaction
    void aUserTakesTheUseCasesAway() {
        Users owner = user("usecase-owner");
        UseCases useCase = useCase(owner, "EURUSD");
        clear();
        em.createNativeQuery("DELETE FROM users WHERE id = ?1").setParameter(1, owner.getId()).executeUpdate();
        assertNull(useCases.findById(useCase.getId()));
        assertEquals(0, rows(useCase.getId()));
    }
}
