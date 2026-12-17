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
package com.merlab.stackflow.pipeline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.application.ml.MLCoreService;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ForbiddenException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.domain.stack.RpnResult;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.ports.SignalStore;
import com.merlab.stackflow.rpn.StackLimitsBean;
import com.merlab.stackflow.storage.dao.ScenarioDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.data.DataManagerService;
import com.merlab.stackflow.storage.data.DataOwner;
import com.merlab.stackflow.storage.entity.Roles;
import com.merlab.stackflow.storage.entity.Users;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * {@link PipelineExecutorBean} and {@link PipelineJobHandler} (GSM3.2): grace owns project 4 and lends signal 1; ada is a
 * member with signal 2, root an ADMIN, and victor only a VIEWER.
 */
class PipelineExecutorBeanTest {

    private static final StackElement LENT = StackElement.signal(List.of(1.0, 2.0));
    private static final StackElement OWN = StackElement.signal(List.of(3.0));

    private final PipelineService pipelines = mock(PipelineService.class);
    private final DataManagerService data = mock(DataManagerService.class);
    private final JobContext context = mock(JobContext.class);
    private PipelineJobHandler handler;
    private PipelineExecutorBean executor;

    @BeforeEach
    void setUp() {
        UserDao users = mock(UserDao.class);
        Map.of("grace", "ANALYST", "ada", "ANALYST", "root", "ADMIN", "victor", "VIEWER").forEach((name, role) -> {
            Users user = new Users(5L, name, name + "@merlab.local", "hash");
            Roles roles = mock(Roles.class);
            when(roles.getName()).thenReturn(role);
            user.setRolesList(List.of(roles));
            when(users.findByUsername(name)).thenReturn(user);
        });
        MerLabCorePort merLabCore = mock(MerLabCorePort.class);
        when(merLabCore.listRpnOperations()).thenReturn(List.of(new OperationDescriptor("lpf", "lpf", "Filter", 2, null,
                null, OperationSource.MERLABCORE_RPN, false)));
        when(merLabCore.evaluate(any(), any(), any(), any()))
                .thenAnswer(call -> new RpnResult(call.getArgument(1), List.of()));
        when(data.findOwner("signal:1")).thenReturn(new DataOwner("grace"));
        when(data.findOwner("signal:2")).thenReturn(new DataOwner("ada"));
        when(data.findOwner("signal:3")).thenReturn(new DataOwner("grace"));
        when(data.load(any(), anyBoolean(), any())).thenReturn(OWN);
        when(data.load(any(), anyBoolean(), eq("signal:1"))).thenReturn(LENT);
        when(data.save(any(), any(), eq("signal:quiet"))).thenReturn("signal:40");
        StackLimitsBean limits = mock(StackLimitsBean.class);
        when(limits.maxDepth()).thenReturn(10);
        executor = new PipelineExecutorBean(pipelines, users, data, new LentData(data, mock(ScenarioDao.class)),
                mock(SignalStore.class), limits, merLabCore, mock(MLCoreService.class),
                new BatchProcessorServiceBean(merLabCore, mock(MLCoreService.class), limits, Runnable::run),
                null, null);
        handler = new PipelineJobHandler(executor);
        program(PipelineStep.of(StepKind.LOAD, "signal:1"), PipelineStep.of(StepKind.RPN, "cutoff lpf"),
                PipelineStep.of(StepKind.SAVE, "signal:quiet"));
    }

    private void program(PipelineStep... steps) {
        PipelineDefinition program = new PipelineDefinition(List.of(steps));
        when(pipelines.toRun(any(), anyBoolean(), anyLong(), any())).thenReturn(new ProgramToRun(
                new SavedPipeline(4, 3, true, program, 5L, null), "grace", Set.of("signal:1")));
    }

    private static Map<String, Object> payload(Object config, String... refs) {
        return Map.of("projectId", 4, "config", config, "data",
                List.of(refs).stream().map(ref -> Map.of("ref", ref, "role", "input")).toList());
    }

    private Map<?, ?> run(String username, Map<String, Object> payload) {
        when(context.username()).thenReturn(username);
        handler.validate(payload);
        return (Map<?, ?>) handler.execute(payload, context).value();
    }

    private List<String> missing(String username, boolean admin, Map<String, Object> payload) {
        ConflictException e = assertThrows(ConflictException.class,
                () -> executor.check(username, admin, PipelineRunRequest.of(payload)));
        List<String> fields = e.details().stream().map(ErrorDetail::field).toList();
        assertTrue(e.getMessage().endsWith("missing: " + String.join(", ", fields)), e.getMessage());
        return fields;
    }

    @Test
    void aMemberRunsWithTheDataOfTheOwner() {
        Map<?, ?> result = run("ada", payload(Map.of("cutoff", 0.2), "signal:2"));
        assertEquals(4L, result.get("projectId"));
        assertEquals(3, result.get("pipelineVersion"));
        assertEquals(Map.of("cutoff", 0.2), result.get("config"));
        assertEquals(List.of(Map.of("ref", "signal:2", "sha256", DataFingerprint.of(OWN)),
                Map.of("ref", "signal:1", "sha256", DataFingerprint.of(LENT))), result.get("data"));
        assertEquals(List.of(Map.of("type", "SIGNAL", "value", List.of(3.0)),
                Map.of("type", "SIGNAL", "value", List.of(1.0, 2.0))), result.get("outputs"));
        assertEquals(List.of("signal:40"), result.get("saved"));
        verify(data).save("ada", LENT, "signal:quiet");
        ArgumentCaptor<JobEvent> events = ArgumentCaptor.forClass(JobEvent.class);
        verify(context, times(6)).emit(events.capture());
        assertEquals(List.of("steps[0] STARTED signal:1", "steps[0] COMPLETED SIGNAL, 2 values",
                "steps[1] STARTED cutoff lpf", "steps[1] COMPLETED SIGNAL, 2 values", "steps[2] STARTED signal:quiet",
                "steps[2] COMPLETED SIGNAL, 2 values; saved signal:40"), events.getAllValues().stream()
                .map(event -> event.node() + " " + event.status() + " " + event.message()).toList());
    }

    @Test
    void whatIsMissingIsTold() {
        assertEquals(List.of("config.cutoff", "signal:3", "signal:9"),
                missing("ada", false, payload(Map.of(), "signal:2", "signal:3", "signal:9")));
        assertEquals(List.of("signal:2"), missing("grace", false, payload(Map.of("cutoff", 1), "signal:2")));
        assertEquals(3, executor.check("root", true, PipelineRunRequest.of(payload(Map.of("cutoff", 1), "signal:2")))
                .version());
        verify(data, never()).load(any(), anyBoolean(), any());
    }

    /** An old version may load what the owner does not lend any more. */
    @Test
    void theLoanEndsWithTheVersionInUse() {
        program(PipelineStep.of(StepKind.LOAD, "signal:3"));
        assertEquals(List.of("signal:3"), missing("ada", false, payload(Map.of())));
        assertEquals(3, executor.check("grace", false, PipelineRunRequest.of(payload(Map.of()))).version());
    }

    @Test
    void stepsWithoutAProject() {
        StepListener silent = mock(StepListener.class);
        PipelineDefinition steps = new PipelineDefinition(List.of(PipelineStep.of(StepKind.RPN, "cutoff lpf"),
                PipelineStep.of(StepKind.SAVE, "signal:quiet")));
        PipelineOutcome outcome = executor.runSteps("ada", steps, List.of(OWN), Map.of("cutoff", 1), silent);
        assertEquals(List.of(OWN), outcome.stack());
        assertEquals(List.of("signal:40"), outcome.saved());
        verify(data).save("ada", OWN, "signal:quiet");
        ConflictException e = assertThrows(ConflictException.class,
                () -> executor.runSteps("ada", steps, List.of(), Map.of(), silent));
        assertEquals("The step cannot run; missing: config.cutoff, data", e.getMessage());
        assertThrows(ForbiddenException.class,
                () -> executor.runSteps("victor", steps, List.of(OWN), Map.of("cutoff", 1), silent));
        verify(pipelines, never()).toRun(any(), anyBoolean(), anyLong(), any());
    }

    /** The order may be old: the roles of today count. */
    @Test
    void onlyWhoMayRunRuns() {
        Map<String, Object> payload = payload(Map.of("cutoff", 1));
        assertThrows(ForbiddenException.class, () -> run("victor", payload));
        assertThrows(ForbiddenException.class, () -> run("deleted", payload));
        run("root", payload);
        verify(pipelines).toRun("root", true, 4, null);
        verify(data).load(eq("root"), eq(true), eq("signal:1"));
    }

    private void refused(String field, Map<String, Object> payload) {
        ValidationFailedException e = assertThrows(ValidationFailedException.class, () -> handler.validate(payload));
        assertEquals(field, e.details().get(0).field());
    }

    @Test
    void aWrongPayloadIsRefused() {
        refused("projectId", Map.of());
        refused("projectId", Map.of("projectId", 0));
        refused("version", Map.of("projectId", 4, "version", 1.5));
        refused("admin", Map.of("projectId", 4, "admin", true));
        refused("data", Map.of("projectId", 4, "data", "signal:1"));
        refused("data[0].ref", Map.of("projectId", 4, "data", List.of(Map.of("ref", "model:1"))));
        refused("config", Map.of("projectId", 4, "config", 1));
        refused("batch", Map.of("projectId", 4, "batch", true));
        refused("batch.size", Map.of("projectId", 4, "batch", Map.of("size", 1)));
        refused("batch.chunkSize", Map.of("projectId", 4, "batch", Map.of("chunkSize", 0)));
        refused("batch.overlap", Map.of("projectId", 4, "batch", Map.of("chunkSize", 5, "overlap", 5)));
        refused("batch.parallelism", Map.of("projectId", 4, "batch", Map.of("parallelism", 17)));
        refused("config.lpf", Map.of("projectId", 4, "config", Map.of("lpf", 1)));
        refused("stackSnapshot[0].ref", Map.of("projectId", 4, "stackSnapshot",
                List.of(Map.of("type", "SIGNAL", "ref", "signal:1"))));
        refused("stackSnapshot[0].type", Map.of("projectId", 4, "stackSnapshot", List.of(Map.of("type", "X"))));
        refused("stackSnapshot[0].value", Map.of("projectId", 4, "stackSnapshot",
                List.of(Map.of("type", "SCALAR", "value", "x"))));
    }

    @Test
    void thePayloadGoesAndComesBack() {
        PipelineRunRequest request = new PipelineRunRequest(4, 2, List.of("signal:1"), Map.of("cutoff", 1),
                List.of(StackElement.scalar(7).withMeta("unit", "V")));
        assertEquals(request, PipelineRunRequest.of(request.toPayload()));
        PipelineRunRequest parts = new PipelineRunRequest(4, 2, List.of(), Map.of(), List.of(), new BatchConfig(9, 2, 3));
        assertEquals(parts, PipelineRunRequest.of(parts.toPayload()));
        assertEquals(parts.batch(), parts.withVersion(7).batch());
        assertEquals(new BatchConfig(10_000, 0, 1),
                PipelineRunRequest.of(Map.of("projectId", 4, "batch", Map.of())).batch());
    }

    /** Both data of two values are cut; the result is the same as at once, and it is stored once. */
    @Test
    void longDataRunsInParts() {
        Map<String, Object> payload = new HashMap<>(payload(Map.of("cutoff", 0.2)));
        Object whole = run("ada", payload).get("outputs");
        payload.put("batch", Map.of("chunkSize", 1));
        Map<?, ?> result = run("ada", payload);
        assertEquals(whole, result.get("outputs"));
        assertEquals(1, ((List<?>) result.get("data")).size());
        assertEquals(List.of("signal:40"), result.get("saved"));
        verify(data, times(2)).save("ada", LENT, "signal:quiet");
        ArgumentCaptor<JobEvent> events = ArgumentCaptor.forClass(JobEvent.class);
        verify(context, times(11)).emit(events.capture());
        assertEquals(List.of("parts STARTED 2 parts, 2 values", "parts[0] COMPLETED 1 of 2", "parts[1] COMPLETED 2 of 2",
                "steps[2] STARTED signal:quiet", "steps[2] COMPLETED SIGNAL, 2 values; saved signal:40"),
                events.getAllValues().subList(6, 11).stream()
                        .map(event -> event.node() + " " + event.status() + " " + event.message()).toList());
        program(PipelineStep.of(StepKind.LOAD, "signal:1"), PipelineStep.of(StepKind.RPN, "fft"));
        assertEquals("steps[1].operation", assertThrows(ValidationFailedException.class,
                () -> executor.check("ada", false, PipelineRunRequest.of(payload))).details().get(0).field());
    }
}
