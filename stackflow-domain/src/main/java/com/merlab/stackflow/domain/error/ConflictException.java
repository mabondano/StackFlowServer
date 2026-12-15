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

/**
 * The request conflicts with the current state (409). Without a more precise code it is
 * {@code CONFLICT}; the subclasses use {@code JOB_NOT_FINISHED}, {@code ALGORITHM_NOT_EXECUTABLE} and
 * {@code CAPABILITY_NOT_SUPPORTED}.
 */
public class ConflictException extends StackflowException {

    private static final long serialVersionUID = 1L;

    public ConflictException(String message) {
        this(ErrorCode.CONFLICT, message);
    }

    /** With one detail for each thing that is missing (GSM3.2). */
    public ConflictException(String message, List<ErrorDetail> details) {
        super(ErrorCode.CONFLICT, message, details, null);
    }

    /** For subclasses and for other 409 codes, such as {@code OPERATION_NOT_ALLOWED}. */
    public ConflictException(ErrorCode code, String message) {
        super(code, message);
        if (code.httpStatus() != 409) {
            throw new IllegalArgumentException(code + " is not a 409 code");
        }
    }
}
