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

import com.merlab.stackflow.domain.error.StackflowException;
import com.merlab.stackflow.domain.pipeline.PipelineStep;

/** A step of a program could not be done (GSM3.1). The code is the one of the cause; the message names the step. */
public class StepFailedException extends StackflowException {

    private static final long serialVersionUID = 1L;

    StepFailedException(int index, PipelineStep step, StackflowException cause) {
        super(cause.code(), "steps[" + index + "] " + step.operation() + ": " + reason(cause), cause.details(), cause);
    }

    /** One part of long data has failed (G3.2). */
    StepFailedException(Chunk part, int parts, StackflowException cause) {
        super(cause.code(), "part " + (part.index() + 1) + " of " + parts + " (values " + part.start() + " to "
                + (part.end() - 1) + "): " + (cause instanceof StepFailedException ? cause.getMessage() : reason(cause)),
                cause.details(), cause);
    }

    /** "Request is invalid" says nothing here; the details do. */
    static String reason(StackflowException cause) {
        return cause.details().isEmpty() ? String.valueOf(cause.getMessage()) : cause.details().get(0).message();
    }
}
