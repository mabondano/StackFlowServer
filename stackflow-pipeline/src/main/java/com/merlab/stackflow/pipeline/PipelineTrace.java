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

import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.List;

/**
 * The stack before the first step and after each one, bottom first.
 *
 * @param start at the beginning
 * @param steps the steps that were done; if one fails, it is the last
 */
public record PipelineTrace(List<StackElement> start, List<Step> steps) {

    /**
     * One step.
     *
     * @param stack   {@code null} if it failed
     * @param message why it failed; {@code null} otherwise
     */
    public record Step(int index, PipelineStep step, List<StackElement> stack, String message) {
    }
}
