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

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.stack.StackElement;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** Keeps the stack after each step, and ends the program when it takes too long. For one run. */
final class TraceListener implements StepListener {

    static final Duration LONGEST = Duration.ofSeconds(60);

    private final List<PipelineTrace.Step> steps = new ArrayList<>();
    private final long maxValues;
    private final long end;
    private long values;

    /** @param maxValues most values of all the stacks together, so an answer stays small enough */
    TraceListener(long maxValues, Duration longest) {
        this.maxValues = maxValues;
        this.end = System.nanoTime() + longest.toNanos();
    }

    @Override
    public void started(int index, PipelineStep step) {
        // completed or failed follows
    }

    @Override
    public void completed(int index, PipelineStep step, List<StackElement> stack, List<String> saved) {
        values += stack.stream().mapToLong(StackElement::size).sum();
        if (values > maxValues) {
            throw new ConflictException("The stacks of all steps together have more than " + maxValues
                    + " values; try it with shorter data");
        }
        steps.add(new PipelineTrace.Step(index, step, stack, null));
    }

    @Override
    public void failed(int index, PipelineStep step, String message) {
        steps.add(new PipelineTrace.Step(index, step, null, message));
    }

    @Override
    public boolean isStopped() {
        return System.nanoTime() - end >= 0;
    }

    /** @param all how many steps the program has */
    List<PipelineTrace.Step> steps(int all) {
        if (steps.size() < all && steps.stream().noneMatch(step -> step.message() != null)) {
            throw new ConflictException("The steps need more than " + LONGEST.toSeconds()
                    + " seconds; save the pipeline and run it as a job");
        }
        return List.copyOf(steps);
    }
}
