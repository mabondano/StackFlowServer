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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.application.ml.MLCoreService;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.RpnResult;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.rpn.StackLimitsBean;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link BatchProcessorServiceBean} (G3.2) with an operation {@code twice}, which cannot calculate with 13. */
class BatchProcessorServiceBeanTest {

    private final MerLabCorePort merLabCore = mock(MerLabCorePort.class);
    private final List<String> log = Collections.synchronizedList(new ArrayList<>());
    private StackElement saved;
    private int stopAfter = Integer.MAX_VALUE;

    private final StepStorage storage = new StepStorage() {
        @Override
        public StackElement load(String ref) {
            log.add("load " + ref);
            return signal(8, 101);
        }

        @Override
        public String save(StackElement element, String target) {
            saved = element;
            return "signal:40";
        }

        @Override
        public <T> T together(Supplier<T> work) {
            return work.get();
        }
    };

    private final StepListener listener = new StepListener() {
        @Override
        public void started(int index, PipelineStep step) {
            log.add(index + " started");
        }

        @Override
        public void completed(int index, PipelineStep step, List<StackElement> stack, List<String> refs) {
            log.add(index + " " + refs);
        }

        @Override
        public void failed(int index, PipelineStep step, String message) {
            log.add(index + " failed " + message);
        }

        @Override
        public void part(Integer index, String status, String message) {
            log.add((index == null ? "" : index + " ") + status + " " + message);
        }

        @Override
        public boolean isStopped() {
            return log.size() >= stopAfter;
        }
    };

    @BeforeEach
    void anEngine() {
        when(merLabCore.listRpnOperations()).thenReturn(List.of(new OperationDescriptor("twice", "twice", "x", 1, null,
                null, OperationSource.MERLABCORE_RPN, false)));
        when(merLabCore.evaluate(any(), any(), any(), any())).thenAnswer(call -> {
            List<StackElement> stack = new ArrayList<>(call.getArgument(1));
            List<Double> values = new ArrayList<>();
            for (Object value : (List<?>) stack.remove(stack.size() - 1).value()) {
                if ((Double) value == 13) {
                    throw new ConflictException("unlucky");
                }
                values.add(2 * (Double) value);
            }
            stack.add(StackElement.signal(values));
            return new RpnResult(stack, List.of(), List.of());
        });
    }

    private static StackElement signal(int length, int first) {
        return StackElement.signal(IntStream.range(0, length).mapToObj(i -> (double) first + i).toList());
    }

    private PipelineOutcome run(Executor threads, BatchConfig batch, List<StackElement> stack, PipelineStep... steps) {
        StackLimitsBean limits = mock(StackLimitsBean.class);
        when(limits.maxDepth()).thenReturn(10);
        return new BatchProcessorServiceBean(merLabCore, mock(MLCoreService.class), limits, threads)
                .run(new PipelineDefinition(List.of(steps)), stack, Map.of(), batch, storage, listener);
    }

    private static final PipelineStep TWICE = PipelineStep.of(StepKind.RPN, "twice");
    private static final PipelineStep SAVE = PipelineStep.of(StepKind.SAVE, "signal:long");

    @Test
    void theResultIsStoredOnce() {
        PipelineOutcome outcome = run(Runnable::run, new BatchConfig(3, 1, 1), List.of(signal(8, 1)), TWICE, SAVE);
        StackElement expected = StackElement.signal(List.of(2.0, 4.0, 6.0, 8.0, 10.0, 12.0, 14.0, 16.0));
        assertEquals(new PipelineOutcome(List.of(expected), Map.of(), List.of("signal:40")), outcome);
        assertEquals(expected, saved);
        assertEquals(List.of("STARTED 3 parts, 8 values", "0 COMPLETED 1 of 3", "1 COMPLETED 2 of 3",
                "2 COMPLETED 3 of 3", "1 started", "1 [signal:40]"), log);
    }

    @Test
    void manyThreadsGiveTheSame() {
        StackElement data = signal(5_000, 100);
        List<StackElement> one = run(Runnable::run, new BatchConfig(7, 2, 1), List.of(data), TWICE).stack();
        log.clear();
        assertEquals(one, run(task -> new Thread(task).start(), new BatchConfig(7, 2, 8), List.of(data), TWICE).stack());
        assertEquals(5_000, ChunkData.length(one.get(0)));
        assertTrue(log.size() <= 101, "events: " + log.size());
        // nobody is free: the thread of the job does everything
        assertEquals(one, run(task -> { }, new BatchConfig(7, 2, 8), List.of(data), TWICE).stack());
    }

    /** The loaded signal is as long as the other one; the weights are not cut. */
    @Test
    void allLongDataIsCut() {
        StackElement weights = StackElement.vector(List.of(0.5));
        PipelineStep load = PipelineStep.of(StepKind.LOAD, "signal:7");
        assertEquals(List.of(weights, signal(8, 1), signal(8, 101)),
                run(Runnable::run, new BatchConfig(4, 0, 1), List.of(weights, signal(8, 1)), load).stack());
        assertEquals(1, log.stream().filter("load signal:7"::equals).count());
        assertEquals("batch can only cut data of the same length, not 8 and 5 values", assertThrows(
                ConflictException.class, () -> run(Runnable::run, new BatchConfig(4, 0, 1), List.of(signal(5, 1)), load))
                .getMessage());
        assertThrows(ConflictException.class,
                () -> run(Runnable::run, new BatchConfig(4, 0, 1), List.of(StackElement.scalar(1)), TWICE));
    }

    @Test
    void onePartFailsAndNothingIsStored() {
        StepFailedException e = assertThrows(StepFailedException.class, () -> run(task -> new Thread(task).start(),
                new BatchConfig(4, 0, 3), List.of(signal(40, 1)), TWICE, SAVE));
        assertEquals("part 4 of 10 (values 12 to 15): steps[0] twice: unlucky", e.getMessage());
        assertEquals("CONFLICT", e.code().name());
        assertEquals(null, saved);
    }

    @Test
    void somebodyStopsIt() {
        stopAfter = 2;
        assertEquals(List.of(),
                run(Runnable::run, new BatchConfig(4, 0, 1), List.of(signal(20, 100)), TWICE, SAVE).stack());
        assertEquals(null, saved);
    }

    @Test
    void aVeryLongResultIsAReference() {
        StackElement data = signal(1_000_001, 100);
        BatchConfig batch = new BatchConfig(500_000, 0, 1);
        assertEquals(List.of(StackElement.ofRef(ElementType.SIGNAL, "signal:40")),
                run(Runnable::run, batch, List.of(data), SAVE).stack());
        assertEquals(1_000_001, ChunkData.length(saved));
        assertTrue(assertThrows(ConflictException.class, () -> run(Runnable::run, batch, List.of(data), TWICE))
                .getMessage().contains("SAVE"));
    }

    @Test
    void whatNeedsEverythingIsRefused() {
        ValidationFailedException e = assertThrows(ValidationFailedException.class, () -> BatchCheck.check(
                new PipelineDefinition(List.of(PipelineStep.of(StepKind.LOAD, "signal:7"), SAVE,
                        PipelineStep.of(StepKind.RPN, "twice norm 3 movavg fft"),
                        PipelineStep.of(StepKind.ALGORITHM, "x.KMeans"), SAVE, SAVE))));
        assertEquals(List.of(new ErrorDetail("steps[1].kind", "with batch, SAVE is only possible at the end"),
                new ErrorDetail("steps[2].operation", "norm needs the whole signal"),
                new ErrorDetail("steps[2].operation", "fft needs the whole signal"),
                new ErrorDetail("steps[3].kind", "with batch, an algorithm would learn from each part alone")),
                e.details());
        BatchCheck.check(new PipelineDefinition(List.of(TWICE, SAVE)));
    }
}
