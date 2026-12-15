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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.pipeline.PipelineExecutor;
import com.merlab.stackflow.pipeline.PipelineRun;
import com.merlab.stackflow.pipeline.PipelineRunRequest;
import com.merlab.stackflow.scenario.Comparison.Difference;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.Roles;
import com.merlab.stackflow.storage.entity.Users;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** {@link ScenarioRegressionJobHandler} (GSM7.2): scenario 5 is equal to its reference, 6 is not, 7 has none. */
class ScenarioRegressionJobHandlerTest {

    private final ScenarioRunService runs = mock(ScenarioRunService.class);
    private final JobContext context = mock(JobContext.class);
    private ScenarioRegressionJobHandler handler;

    @BeforeEach
    void setUp() {
        UserDao users = mock(UserDao.class);
        Users ada = new Users(5L, "ada", "ada@merlab.local", "hash");
        Roles analyst = mock(Roles.class);
        when(analyst.getName()).thenReturn("ANALYST");
        ada.setRolesList(List.of(analyst));
        when(users.findByUsername("ada")).thenReturn(ada);
        PipelineExecutor executor = mock(PipelineExecutor.class);
        when(executor.run(any(), any(), any())).thenReturn(mock(PipelineRun.class));
        PipelineRunRequest request = new PipelineRunRequest(4, 1, List.of(), Map.of(), List.of());
        for (long id : List.of(5L, 6L, 7L)) {
            when(runs.start(any(), anyBoolean(), eq(id), any(), any())).thenReturn(new ScenarioRunService.Started(id + 10,
                    request, new ScenarioReadiness(id, ScenarioReadiness.State.READY, List.of(), null, request)));
        }
        when(runs.complete(anyLong(), any())).thenReturn(true);
        when(runs.compareToReference(5, 15, 0.5)).thenReturn(new Comparison(1, 15, 0, List.of(), List.of(), 0.5));
        when(runs.compareToReference(6, 16, 0.5)).thenReturn(new Comparison(2, 16, 1,
                List.of(new Difference("metrics.mse", 1.0, 2.0, 1.0)), List.of("program"), 0.5));
        when(runs.compareToReference(7, 17, 0.5)).thenThrow(new ConflictException("Scenario 7 has no reference run"));
        when(context.username()).thenReturn("ada");
        when(context.jobId()).thenReturn(JobId.create());
        handler = new ScenarioRegressionJobHandler(runs, executor, users);
    }

    private JobResult run(Integer... ids) {
        return handler.execute(Map.of("scenarioIds", List.of(ids), "tolerance", 0.5, "revision", "LATEST"), context);
    }

    private static Map<?, ?> value(JobResult result) {
        assertTrue(result.success());
        return (Map<?, ?>) result.value();
    }

    @Test
    void equalResultsPass() {
        Map<?, ?> value = value(run(5));
        assertEquals(true, value.get("passed"));
        assertEquals(15L, ((Map<?, ?>) ((List<?>) value.get("runs")).get(0)).get("runId"));
    }

    @Test
    void oneDifferenceIsEnough() {
        Map<?, ?> value = value(run(5, 6));
        assertEquals(false, value.get("passed"));
        Map<?, ?> second = (Map<?, ?>) ((List<?>) value.get("runs")).get(1);
        assertEquals("COMPLETED", second.get("status"));
        assertEquals(List.of("program"), ((Map<?, ?>) second.get("comparison")).get("changed"));
        ArgumentCaptor<JobEvent> events = ArgumentCaptor.forClass(JobEvent.class);
        verify(context, atLeastOnce()).emit(events.capture());
        assertEquals(List.of("equal to run 1", "differences: 1, with run 2; changed: program"),
                events.getAllValues().stream().filter(e -> "COMPARED".equals(e.status())).map(JobEvent::message).toList());
    }

    @Test
    void withoutAReferenceItDoesNotPass() {
        assertEquals(false, value(run(5, 7)).get("passed"));
        JobResult alone = run(7);
        assertFalse(alone.success());
        assertEquals("Scenario 7 has no reference run", alone.errorMessage());
    }

    /** For a schedule: the list is made when the job runs. */
    @Test
    void withoutIdsAllWithAReference() {
        when(runs.withReference("ada", false)).thenReturn(List.of(5L, 6L));
        Map<?, ?> value = value(handler.execute(Map.of("tolerance", 0.5), context));
        assertEquals(2, ((List<?>) value.get("runs")).size());
        verify(runs).start(eq("ada"), eq(false), eq(6L), eq(Revision.FIXED), any());
    }

    @Test
    void thePayload() {
        ScenarioRegressionOrder all = ScenarioRegressionOrder.of(Map.of());
        assertEquals(new ScenarioRegressionOrder(List.of(), Revision.FIXED, 1e-9), all);
        assertEquals(all, ScenarioRegressionOrder.of(all.toPayload()));
        ScenarioRegressionOrder some = new ScenarioRegressionOrder(List.of(5L), Revision.LATEST, 0);
        assertEquals(some, ScenarioRegressionOrder.of(some.toPayload()));
        for (Object wrong : List.of(-1, "much", Double.NaN, Double.POSITIVE_INFINITY)) {
            assertEquals("tolerance", assertThrows(ValidationFailedException.class,
                    () -> handler.validate(Map.of("tolerance", wrong))).details().get(0).field());
        }
        assertThrows(ValidationFailedException.class, () -> handler.validate(Map.of("scenarioIds", List.of())));
        assertThrows(ValidationFailedException.class, () -> handler.validate(Map.of("admin", true)));
    }
}
