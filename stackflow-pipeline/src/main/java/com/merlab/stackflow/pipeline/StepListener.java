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

import com.merlab.stackflow.domain.merlynix.ProgramAlert;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.List;

/** Hears how a program goes on (GSM3.1). Steps count from 0, as in {@code steps[0]}. */
public interface StepListener {

    void started(int index, PipelineStep step);

    /**
     * @param stack what lies on the stack now, bottom first
     * @param saved references of what this step has stored; usually empty
     */
    void completed(int index, PipelineStep step, List<StackElement> stack, List<String> saved);

    /** The program ends here. */
    void failed(int index, PipelineStep step, String message);

    /** A line {@code alert} of a Merlynix program whose condition was true (N2.2). */
    default void alert(int index, ProgramAlert alert) {
        // the result has it too
    }

    /**
     * With {@code batch}, how far the parts are (G3.2); it may come from several threads.
     *
     * @param index the part, from 0; {@code null} for all together
     */
    default void part(Integer index, String status, String message) {
        // only for who wants to know
    }

    /** Asked before each step; {@code true} ends the program without an error. */
    boolean isStopped();
}
