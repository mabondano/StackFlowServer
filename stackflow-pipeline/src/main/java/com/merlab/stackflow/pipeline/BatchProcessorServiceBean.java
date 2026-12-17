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

import com.merlab.stackflow.application.ml.MLCoreService;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.StackflowException;
import com.merlab.stackflow.domain.monitor.MetricSource;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.jobs.WorkerServiceBean;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.rpn.StackLimitsBean;
import com.merlab.stackflow.rpn.StackSession;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * {@link BatchProcessorService}. The thread of the job calculates parts, too, and never waits for a part that has not
 * started: so it also works when no other thread is free.
 */
@ApplicationScoped
public class BatchProcessorServiceBean implements BatchProcessorService, MetricSource {

    /** At most so many events tell how far it is: each one is stored. */
    private static final int MAX_EVENTS = 100;

    private final PipelineRunner runner;
    private final StackLimitsBean limits;
    private final Executor threads;
    private final AtomicInteger running = new AtomicInteger();

    @Inject
    public BatchProcessorServiceBean(MerLabCorePort merLabCore, MLCoreService mlCore, StackLimitsBean limits) {
        this(merLabCore, mlCore, limits, WorkerServiceBean.withLogContext(WorkerServiceBean.ownThreads()));
    }

    BatchProcessorServiceBean(MerLabCorePort merLabCore, MLCoreService mlCore, StackLimitsBean limits,
            Executor threads) {
        this.runner = new PipelineRunner(merLabCore, mlCore, null);
        this.limits = limits;
        this.threads = threads;
    }

    @Override
    public void check(PipelineDefinition program) {
        BatchCheck.check(program);
    }

    @Override
    public Map<String, Double> metrics() {
        return Map.of("batch.running", running.doubleValue());
    }

    @Override
    public PipelineOutcome run(PipelineDefinition program, List<StackElement> stack, Map<String, Object> config,
            BatchConfig batch, StepStorage storage, StepListener listener) {
        running.incrementAndGet();
        try {
            return calculate(program, stack, config, batch, storage, listener);
        } finally {
            running.decrementAndGet();
        }
    }

    private PipelineOutcome calculate(PipelineDefinition program, List<StackElement> stack, Map<String, Object> config,
            BatchConfig batch, StepStorage storage, StepListener listener) {
        int body = BatchCheck.body(program);
        Map<String, StackElement> loaded = new HashMap<>();
        for (PipelineStep step : program.steps().subList(0, body)) {
            if (step.kind() == StepKind.LOAD && !loaded.containsKey(step.operation())) {
                loaded.put(step.operation(), storage.load(step.operation()));
            }
        }
        List<StackElement> all = new ArrayList<>(stack);
        all.addAll(loaded.values());
        int length = all.stream().mapToInt(ChunkData::length).max().orElse(-1);
        if (length < 1) {
            throw new ConflictException("batch needs a signal, a vector or a dataset to cut");
        }
        List<Chunk> chunks = ChunkPlanner.plan(length, batch);
        if (chunks.size() > 1) {
            shortOrEqual(all, length, batch);
        }
        listener.part(null, "STARTED", chunks.size() + (chunks.size() == 1 ? " part, " : " parts, ") + length + " values");
        PipelineDefinition steps = new PipelineDefinition(program.steps().subList(0, body));
        List<List<StackElement>> results = new Parts(chunks, batch.parallelism(), listener).run(
                chunk -> part(steps, stack, loaded, length, config, chunk, listener));
        if (results == null) {
            return new PipelineOutcome(List.of(), Map.of(), List.of());
        }
        return save(program, body, join(results, chunks, batch.overlap()), storage, listener);
    }

    /** Between the weights of a filter and a second signal there must be a clear difference. */
    private static void shortOrEqual(List<StackElement> all, int length, BatchConfig batch) {
        for (StackElement element : all) {
            int other = ChunkData.length(element);
            if (other != length && other >= batch.chunkSize() - batch.overlap()) {
                throw new ConflictException("batch can only cut data of the same length, not " + length + " and " + other
                        + " values");
            }
        }
    }

    private List<StackElement> part(PipelineDefinition steps, List<StackElement> stack, Map<String, StackElement> loaded,
            int length, Map<String, Object> config, Chunk chunk, StepListener listener) {
        StackSession session = new StackSession(UUID.randomUUID().toString(), limits.maxDepth(),
                MerLabCorePort.MAX_VALUES);
        session.push(stack.stream().map(element -> cut(element, length, chunk)).toList());
        return runner.run(steps, session, config, new Part(ref -> cut(loaded.get(ref), length, chunk)),
                new Quiet(listener)).stack();
    }

    private static StackElement cut(StackElement element, int length, Chunk chunk) {
        return ChunkData.length(element) == length ? ChunkData.cut(element, chunk) : element;
    }

    private static List<StackElement> join(List<List<StackElement>> results, List<Chunk> chunks, int overlap) {
        int depth = results.get(0).size();
        if (results.stream().anyMatch(stack -> stack.size() != depth)) {
            throw new ConflictException("the parts leave a different number of elements on the stack");
        }
        List<StackElement> joined = new ArrayList<>();
        for (int i = 0; i < depth; i++) {
            int place = i;
            joined.add(ChunkData.join(results.stream().map(stack -> stack.get(place)).toList(), chunks, overlap));
        }
        return joined;
    }

    /** The {@code SAVE} steps at the end, with the whole result. */
    private static PipelineOutcome save(PipelineDefinition program, int body, List<StackElement> joined,
            StepStorage storage, StepListener listener) {
        List<StackElement> stack = new ArrayList<>(joined);
        List<PipelineStep> steps = program.steps();
        long size = stack.stream().mapToLong(StackElement::size).sum();
        long below = stack.isEmpty() ? 0 : size - stack.get(stack.size() - 1).size();
        if ((body < steps.size() ? below : size) > MerLabCorePort.MAX_VALUES) {
            throw new ConflictException("the result has more than " + MerLabCorePort.MAX_VALUES
                    + " values; end the pipeline with a step SAVE, and the result has only its reference");
        }
        List<String> saved = new ArrayList<>();
        for (int i = body; i < steps.size() && !listener.isStopped(); i++) {
            PipelineStep step = steps.get(i);
            listener.started(i, step);
            String ref;
            try {
                if (stack.isEmpty()) {
                    throw new ConflictException("there is nothing on the stack to save");
                }
                ref = storage.save(stack.get(stack.size() - 1), step.operation());
            } catch (StackflowException e) {
                listener.failed(i, step, StepFailedException.reason(e));
                throw new StepFailedException(i, step, e);
            }
            saved.add(ref);
            listener.completed(i, step, stack, List.of(ref));
        }
        if (size > MerLabCorePort.MAX_VALUES && !saved.isEmpty()) {
            StackElement top = stack.remove(stack.size() - 1);
            stack.add(StackElement.ofRef(top.type() == ElementType.DATASET ? top.type() : ElementType.SIGNAL,
                    saved.get(0)));
        }
        return new PipelineOutcome(stack, Map.of(), saved);
    }

    /** What calculates one part. */
    private interface Work {

        List<StackElement> run(Chunk chunk);
    }

    /** Gives the parts to the threads. */
    private final class Parts {

        private final List<Chunk> chunks;
        private final int parallelism;
        private final StepListener listener;
        private final List<CompletableFuture<List<StackElement>>> results = new ArrayList<>();
        private final AtomicInteger next = new AtomicInteger();
        private final AtomicInteger done = new AtomicInteger();
        private final AtomicBoolean failed = new AtomicBoolean();

        private Parts(List<Chunk> chunks, int parallelism, StepListener listener) {
            this.chunks = chunks;
            this.parallelism = parallelism;
            this.listener = listener;
            chunks.forEach(chunk -> results.add(new CompletableFuture<>()));
        }

        /** @return the stack of every part, or {@code null} if it was stopped */
        private List<List<StackElement>> run(Work work) {
            for (int i = 1; i < Math.min(parallelism, chunks.size()); i++) {
                threads.execute(() -> calculate(work));
            }
            calculate(work);
            int started = Math.min(next.get(), chunks.size());
            List<List<StackElement>> all = new ArrayList<>();
            for (int i = 0; i < started; i++) {
                try {
                    all.add(results.get(i).join());
                } catch (CompletionException e) {
                    if (e.getCause() instanceof StackflowException cause) {
                        throw new StepFailedException(chunks.get(i), chunks.size(), cause);
                    }
                    throw new IllegalStateException("Part " + i, e.getCause());
                }
            }
            return all.size() < chunks.size() || listener.isStopped() ? null : all;
        }

        private void calculate(Work work) {
            while (!failed.get() && !listener.isStopped()) {
                int i = next.getAndIncrement();
                if (i >= chunks.size()) {
                    return;
                }
                try {
                    List<StackElement> stack = work.run(chunks.get(i));
                    tell(i);
                    results.get(i).complete(stack);
                } catch (Throwable e) { // also without memory: the thread of the job waits for this part
                    failed.set(true);
                    results.get(i).completeExceptionally(e);
                }
            }
        }

        private void tell(int index) {
            int now = done.incrementAndGet();
            int total = chunks.size();
            if (total <= MAX_EVENTS || now == total || now % (total / MAX_EVENTS + 1) == 0) {
                listener.part(index, "COMPLETED", now + " of " + total);
            }
        }
    }

    /** A part gets its piece of the loaded data. It cannot store anything. */
    private record Part(Function<String, StackElement> pieces) implements StepStorage {

        @Override
        public StackElement load(String ref) {
            return pieces.apply(ref);
        }

        @Override
        public String save(StackElement element, String target) {
            throw new ConflictException("a part cannot store anything");
        }

        @Override
        public <T> T together(Supplier<T> work) {
            return work.get();
        }
    }

    /** The steps of every part would be too many events; only the end of the job matters here. */
    private record Quiet(StepListener job) implements StepListener {

        @Override
        public void started(int index, PipelineStep step) {
            // the parts are told
        }

        @Override
        public void completed(int index, PipelineStep step, List<StackElement> stack, List<String> saved) {
            // the parts are told
        }

        @Override
        public void failed(int index, PipelineStep step, String message) {
            // the job tells it
        }

        @Override
        public boolean isStopped() {
            return job.isStopped();
        }
    }
}
