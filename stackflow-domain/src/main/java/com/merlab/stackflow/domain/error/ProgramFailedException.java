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
package com.merlab.stackflow.domain.error;

import java.util.List;

/** A Merlynix program cannot go on (N2.1). The message begins with the line; the code is the one of the cause. */
public class ProgramFailedException extends StackflowException {

    private static final long serialVersionUID = 1L;

    public ProgramFailedException(int line, String reason) {
        super(ErrorCode.UNPROCESSABLE_RESULT, "line " + line + ": " + reason);
    }

    public ProgramFailedException(int line, StackflowException cause) {
        super(cause.code(), "line " + line + ": " + (cause.details().isEmpty() ? cause.getMessage()
                : cause.details().get(0).message()), List.of(), cause);
    }
}
