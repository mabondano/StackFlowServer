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

import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.List;
import java.util.Map;

/** Runs a program on long data in parts (G3.2). */
public interface BatchProcessorService {

    /** @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) if the program cannot run in parts */
    void check(PipelineDefinition program);

    /**
     * Cuts the longest data, calculates the parts and puts the results together. Data of the same length is cut in the
     * same places; shorter data, such as the weights of a filter, goes whole to every part. {@code SAVE} at the end stores
     * the whole result once. If one part fails, everything fails and nothing is stored.
     *
     * <p>A saved result with more than {@link com.merlab.stackflow.ports.MerLabCorePort#MAX_VALUES} values comes back as a
     * reference, such as {@code signal:40}.</p>
     *
     * @param stack what lies on the stack at the beginning, bottom first
     * @param storage for {@code LOAD} and {@code SAVE}
     * @throws StepFailedException if a part or a {@code SAVE} fails
     */
    PipelineOutcome run(PipelineDefinition program, List<StackElement> stack, Map<String, Object> config,
            BatchConfig batch, StepStorage storage, StepListener listener);
}
