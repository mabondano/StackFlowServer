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

import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.merlynix.ProgramAlert;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.stack.StackElement;
import java.time.Instant;
import java.util.List;

/**
 * The steps of a program as events of its job (GSM3.2), and the end of the job as the sign to stop.
 *
 * @param prefix before the node {@code steps[0]}; empty if the job runs only one program
 */
public record JobStepEvents(JobContext context, String prefix) implements StepListener {

    /** Longest message of an event in the database. */
    private static final int MAX_MESSAGE = 2048;

    @Override
    public void started(int index, PipelineStep step) {
        emit(index, "STARTED", step.operation());
    }

    @Override
    public void completed(int index, PipelineStep step, List<StackElement> stack, List<String> saved) {
        StackElement top = stack.isEmpty() ? null : stack.get(stack.size() - 1);
        emit(index, "COMPLETED", (top == null ? "the stack is empty"
                : top.type() + ", " + top.size() + (top.size() == 1 ? " value" : " values"))
                + (saved.isEmpty() ? "" : "; saved " + String.join(", ", saved)));
    }

    @Override
    public void failed(int index, PipelineStep step, String message) {
        emit(index, "FAILED", message);
    }

    @Override
    public void alert(int index, ProgramAlert alert) {
        emit(index, "ALERT", MerlynixSteps.describe(alert));
    }

    @Override
    public void part(Integer index, String status, String message) {
        emit(context, prefix + (index == null ? "parts" : "parts[" + index + "]"), status, message);
    }

    private void emit(int index, String status, String message) {
        emit(context, prefix + "steps[" + index + "]", status, message);
    }

    /** One event, with a message that fits into the database. */
    public static void emit(JobContext context, String node, String status, String message) {
        context.emit(JobEvent.of(Instant.now(), node, status,
                message != null && message.length() > MAX_MESSAGE ? message.substring(0, MAX_MESSAGE) : message));
    }

    @Override
    public boolean isStopped() {
        return context.isCancellationRequested();
    }
}
