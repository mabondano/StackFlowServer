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
package com.merlab.stackflow.scenario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ForbiddenException;
import com.merlab.stackflow.domain.error.UnprocessableResultException;
import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.jobs.JobFinishedEvent;
import com.merlab.stackflow.pipeline.PipelineExecutor;
import com.merlab.stackflow.pipeline.PipelineRun;
import com.merlab.stackflow.pipeline.PipelineRunRequest;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.Roles;
import com.merlab.stackflow.storage.entity.Users;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** {@link ScenarioJobHandler} (GSM6.1): scenarios 5 and 6 of ada are ready, 7 is not, and 99 does not exist. */
class ScenarioJobHandlerTest {

    private final ScenarioRunService runs = mock(ScenarioRunService.class);
    private final PipelineExecutor executor = mock(PipelineExecutor.class);
    private final JobContext context = mock(JobContext.class);
    private final PipelineRun done = mock(PipelineRun.class);
    private final JobId job = JobId.create();
    private ScenarioJobHandler handler;

    @BeforeEach
    void setUp() {
        UserDao users = mock(UserDao.class);
        Map.of("ada", "ANALYST", "root", "ADMIN", "victor", "VIEWER").forEach((name, role) -> {
            Users user = new Users(5L, name, name + "@merlab.local", "hash");
            Roles roles = mock(Roles.class);
            when(roles.getName()).thenReturn(role);
            user.setRolesList(List.of(roles));
            when(users.findByUsername(name)).thenReturn(user);
        });
        for (long id : List.of(5L, 6L)) {
            when(runs.start(any(), anyBoolean(), eq(id), any(), any())).thenReturn(new ScenarioRunService.Started(id + 10,
                    request(id), new ScenarioReadiness(id, ScenarioReadiness.State.READY, List.of(), null, request(id))));
            when(executor.run(any(), eq(request(id)), any())).thenReturn(done);
        }
        when(runs.start(any(), anyBoolean(), eq(7L), any(), any())).thenReturn(new ScenarioRunService.Started(17L, null,
                new ScenarioReadiness(7, ScenarioReadiness.State.NOT_READY, List.of(new ErrorDetail("projectId", "x")),
                        null, null)));
        when(runs.start(any(), anyBoolean(), eq(99L), any(), any())).thenReturn(new ScenarioRunService.Started(null, null,
                ScenarioReadiness.refused(99, ScenarioReadiness.State.NOT_FOUND)));
        when(runs.complete(anyLong(), any())).thenReturn(true);
        when(context.username()).thenReturn("ada");
        when(context.jobId()).thenReturn(job);
        handler = new ScenarioJobHandler(runs, executor, users);
    }

    private static PipelineRunRequest request(long id) {
        return new PipelineRunRequest(4, (int) id, List.of(), Map.of(), List.of());
    }

    private JobResult run(Integer... ids) {
        return handler.execute(Map.of("scenarioIds", List.of(ids)), context);
    }

    private List<String> events() {
        ArgumentCaptor<JobEvent> events = ArgumentCaptor.forClass(JobEvent.class);
        verify(context, atLeastOnce()).emit(events.capture());
        return events.getAllValues().stream().map(e -> e.node() + " " + e.status() + " " + e.message()).toList();
    }

    @Test
    void aFailureDoesNotStopTheOthers() {
        when(executor.run(any(), eq(request(5)), any())).thenThrow(new UnprocessableResultException("too large", null));
        JobResult result = run(5, 7, 99, 6);
        assertTrue(result.success());
        assertEquals(List.of(
                Map.of("scenarioId", 5L, "runId", 15L, "status", "FAILED", "error",
                        Map.of("code", "UNPROCESSABLE_RESULT", "message", "too large")),
                Map.of("scenarioId", 7L, "runId", 17L, "status", "FAILED", "error",
                        Map.of("code", "CONFLICT", "message", "Scenario 7 is not ready; missing: projectId")),
                Map.of("scenarioId", 99L, "status", "FAILED", "error",
                        Map.of("code", "NOT_FOUND", "message", "Scenario not found: 99")),
                Map.of("scenarioId", 6L, "runId", 16L, "status", "COMPLETED")),
                ((Map<?, ?>) result.value()).get("runs"));
        verify(runs).fail(15, "UNPROCESSABLE_RESULT", "too large");
        verify(runs).complete(16, done);
        verify(runs).start("ada", false, 5, Revision.FIXED, job.toString());
        assertEquals(List.of("scenario:5 STARTED version 5", "scenario:5 FAILED too large",
                "scenario:7 FAILED Scenario 7 is not ready; missing: projectId",
                "scenario:99 FAILED Scenario not found: 99", "scenario:6 STARTED version 6",
                "scenario:6 COMPLETED run 16"), events());
    }

    @Test
    void withoutAnyResultTheJobFails() {
        JobResult result = run(7, 99);
        assertFalse(result.success());
        assertEquals("CONFLICT", result.errorCode());
        when(executor.run(any(), eq(request(5)), any())).thenThrow(new IllegalStateException("secret"));
        result = run(5);
        assertEquals("INTERNAL_ERROR", result.errorCode());
        assertFalse(result.errorMessage().contains("secret"));
    }

    @Test
    void aDeletedScenario() {
        when(runs.complete(16, done)).thenReturn(false);
        assertEquals("NOT_FOUND", run(6).errorCode());
        verify(runs, never()).fail(anyLong(), any(), any());
    }

    /** The end of the job closes the run; nothing is stored here. */
    @Test
    void aCancelledJobStops() {
        when(context.isCancellationRequested()).thenReturn(false, true);
        run(5, 6);
        verify(runs, never()).complete(anyLong(), any());
        verify(runs, never()).start(any(), anyBoolean(), eq(6L), any(), any());
    }

    /** The roles of today, never those of the payload. */
    @Test
    void onlyWhoMayRunRuns() {
        when(context.username()).thenReturn("victor", "victor", "victor");
        assertThrows(ForbiddenException.class, () -> run(5));
        when(context.username()).thenReturn(null);
        assertThrows(ForbiddenException.class, () -> run(5));
        when(context.username()).thenReturn("root");
        run(5);
        verify(runs).start(eq("root"), eq(true), eq(5L), any(), anyString());
    }

    @Test
    void theEndOfAJobClosesItsRuns() {
        UseCaseRunService useCaseRuns = mock(UseCaseRunService.class);
        ScenarioRunCloser closer = new ScenarioRunCloser(runs, useCaseRuns, Runnable::run);
        doThrow(new IllegalStateException("no database")).when(runs).closeLeftBehind(null);
        closer.onJobFinished(new JobFinishedEvent(job, JobStatus.CANCELLED));
        verify(runs).closeLeftBehind(job.toString());
        closer.closeLeftBehind();
        verify(runs).closeLeftBehind(null);
        verify(useCaseRuns).closeLeftBehind(job.toString());
        verify(useCaseRuns).closeLeftBehind(null);
    }
}
