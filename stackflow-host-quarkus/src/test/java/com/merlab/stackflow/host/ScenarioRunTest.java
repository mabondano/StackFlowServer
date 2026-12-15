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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.application.project.ProjectService;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.pipeline.PipelineOutcome;
import com.merlab.stackflow.pipeline.PipelineRun;
import com.merlab.stackflow.pipeline.PipelineService;
import com.merlab.stackflow.scenario.Revision;
import com.merlab.stackflow.scenario.ScenarioContent;
import com.merlab.stackflow.scenario.ScenarioManager;
import com.merlab.stackflow.scenario.ScenarioReadiness;
import com.merlab.stackflow.scenario.ScenarioRunOrder;
import com.merlab.stackflow.scenario.ScenarioRunService;
import com.merlab.stackflow.storage.dao.JobQueueDao;
import com.merlab.stackflow.storage.dao.ScenarioDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.data.DataManagerService;
import com.merlab.stackflow.storage.entity.ScenarioRuns;
import com.merlab.stackflow.storage.entity.Users;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@code ScenarioRunServiceBean} (GSM6.1) on stackflowdb_test; every test is rolled back. */
@QuarkusTest
class ScenarioRunTest {

    private static final String OWNER = "run-owner";
    private static final String MEMBER = "run-member";

    @Inject
    ScenarioRunService runs;

    @Inject
    ScenarioManager scenarios;

    @Inject
    ScenarioDao dao;

    @Inject
    PipelineService pipelines;

    @Inject
    ProjectService projects;

    @Inject
    DataManagerService data;

    @Inject
    UserDao users;

    @Inject
    JobQueueDao jobs;

    @Inject
    EntityManager em;

    private long project;
    private long memberId;

    private long scenario() {
        for (String name : List.of(OWNER, MEMBER)) {
            users.save(new Users(null, name, name + "@merlab.local", "x".repeat(60)));
        }
        memberId = users.findByUsername(MEMBER).getId();
        project = projects.create(OWNER, "Voice", null).getId();
        projects.addMember(OWNER, false, project, memberId);
        program("norm");
        String signal = data.save(MEMBER, StackElement.signal(List.of(1.0, 2.0, 4.0)), "signal:voice");
        return scenarios.create(MEMBER, false, new ScenarioContent("Voice", null, project, null,
                List.of(new ScenarioContent.Data(signal, "input")), Map.of(), List.of())).id();
    }

    private void program(String operation) {
        pipelines.save(OWNER, false, project,
                new PipelineDefinition(List.of(PipelineStep.of(StepKind.RPN, operation))));
    }

    private ScenarioRuns stored(Long id) {
        em.flush();
        em.clear();
        return dao.findRun(id);
    }

    @Test
    @TestTransaction
    void fixedOrLatest() {
        long id = scenario();
        program("mean");
        assertEquals(1, runs.check(OWNER, false, id, Revision.FIXED).request().version());
        ScenarioRunService.Started latest = runs.start(OWNER, false, id, Revision.LATEST, "job-1");
        assertEquals(2, latest.request().version());
        ScenarioRuns run = stored(latest.runId());
        assertEquals("RUNNING LATEST 2 " + project, run.getStatus() + " " + run.getRevision() + " "
                + run.getPipelineVersion() + " " + run.getProjectId());
        assertTrue(run.getStepsJson().contains("mean"), run.getStepsJson());
        assertEquals(users.findByUsername(OWNER).getId(), run.getUser().getId());
    }

    @Test
    @TestTransaction
    void itEndsOnlyOnce() {
        long id = scenario();
        ScenarioRunService.Started started = runs.start(MEMBER, false, id, Revision.FIXED, "job-1");
        PipelineRun result = new PipelineRun(project, 1, pipelines.find(project, 1).pipeline().program(), Map.of(),
                List.of(new PipelineRun.UsedData("signal:1", "ab")),
                new PipelineOutcome(List.of(StackElement.scalar(2)), Map.of("mse", 0.5),
                        List.of()));
        assertTrue(runs.complete(started.runId(), result));
        runs.fail(started.runId(), "X", "too late");
        assertFalse(runs.complete(started.runId(), result));
        ScenarioRuns run = stored(started.runId());
        assertEquals("COMPLETED", run.getStatus());
        assertNull(run.getErrorCode());
        assertNotNull(run.getFinishedAt());
        assertTrue(run.getDataJson().contains("signal:1"));
        assertTrue(run.getOutputsJson().contains("SCALAR"));
        em.clear();
        scenarios.delete(MEMBER, false, id);
        em.flush();
        em.clear();
        assertFalse(runs.complete(started.runId(), result));
    }

    @Test
    @TestTransaction
    void whoCannotRunIt() {
        long id = scenario();
        projects.removeMember(OWNER, false, project, memberId);
        assertEquals(ScenarioReadiness.State.FORBIDDEN, runs.check(MEMBER, false, id, Revision.FIXED).state());
        assertTrue(runs.check(OWNER, false, id, Revision.FIXED).ready(), "the owner runs with the data of the scenario");
        users.save(new Users(null, "run-stranger", "run-stranger@merlab.local", "x".repeat(60)));
        assertNull(runs.start("run-stranger", false, id, Revision.FIXED, "job-1").runId());
        assertEquals(0, dao.countRuns(id), "a stranger leaves no trace");

        ScenarioRunService.Started refused = runs.start(MEMBER, false, id, Revision.FIXED, "job-1");
        assertNull(refused.request());
        ScenarioRuns run = stored(refused.runId());
        assertEquals("FAILED FORBIDDEN", run.getStatus() + " " + run.getErrorCode());
        scenarios.update(MEMBER, false, id,
                new ScenarioContent("Voice", null, null, null, List.of(), Map.of(), List.of()));
        assertEquals("projectId", runs.check(MEMBER, false, id, Revision.LATEST).missing().get(0).field());
    }

    @Test
    @TestTransaction
    void manyAtOnce() {
        long id = scenario();
        long draft = scenarios.create(MEMBER, false,
                new ScenarioContent("Draft", null, null, null, List.of(), Map.of(), List.of())).id();
        ScenarioRunService.Batch batch = runs.checkMany(MEMBER, false,
                new ScenarioRunOrder(List.of(draft, id, 999_999_999L, id), Revision.FIXED));
        assertEquals(List.of(id), batch.accepted());
        assertEquals(List.of("NOT_READY", "NOT_FOUND"), batch.skipped().stream().map(one -> one.state().name()).toList());
        ConflictException e = assertThrows(ConflictException.class,
                () -> runs.checkMany(OWNER, false, new ScenarioRunOrder(List.of(draft), Revision.FIXED)));
        assertEquals("scenario:" + draft + " NOT_FOUND", e.details().get(0).field() + " " + e.details().get(0).message());
    }

    /** A restart, a timeout or a cancellation: the run gets the end of its job. */
    @Test
    @TestTransaction
    void theRunGetsTheEndOfItsJob() {
        long id = scenario();
        JobId restarted = job(JobStatus.FAILED);
        JobId cancelled = job(JobStatus.CANCELLED);
        JobId running = job(JobStatus.RUNNING);
        long first = runs.start(OWNER, false, id, Revision.FIXED, restarted.toString()).runId();
        long second = runs.start(OWNER, false, id, Revision.FIXED, cancelled.toString()).runId();
        long third = runs.start(OWNER, false, id, Revision.FIXED, running.toString()).runId();
        em.flush();
        runs.closeLeftBehind(cancelled.toString());
        assertEquals("RUNNING", stored(first).getStatus());
        assertEquals("CANCELLED", stored(second).getStatus());
        assertNull(stored(second).getErrorCode());
        runs.closeLeftBehind(null);
        ScenarioRuns run = stored(first);
        assertEquals("FAILED SERVER_RESTART restarted", run.getStatus() + " " + run.getErrorCode() + " "
                + run.getErrorMessage());
        assertNotNull(run.getFinishedAt());
        assertEquals("RUNNING", stored(third).getStatus());
    }

    private JobId job(JobStatus status) {
        Job job = Job.create(JobType.ML_SCENARIO, Map.of(), null, OWNER, Instant.now());
        jobs.save(job);
        if (status != JobStatus.CANCELLED) {
            jobs.updateStatus(job.id(), JobStatus.RUNNING, Instant.now());
        }
        if (status == JobStatus.FAILED) {
            jobs.saveResult(job.id(), JobResult.failure("SERVER_RESTART", "restarted"));
        }
        if (status != JobStatus.RUNNING) {
            jobs.updateStatus(job.id(), status, Instant.now());
        }
        return job.id();
    }
}
