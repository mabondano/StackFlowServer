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
import java.util.Objects;

/**
 * Root of the StackFlowServer exception hierarchy (DISENO_CLASES_REST §3.8).
 *
 * <p>Every subclass carries an {@link ErrorCode}; the exception mapper takes the HTTP status from it
 * and builds an {@code ErrorDTO}. Unchecked, so services and beans do not have to declare it.</p>
 */
public abstract class StackflowException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final ErrorCode code;
    private final List<ErrorDetail> details;

    protected StackflowException(ErrorCode code, String message, List<ErrorDetail> details, Throwable cause) {
        super(message, cause);
        this.code = Objects.requireNonNull(code, "code");
        this.details = details == null ? List.of() : List.copyOf(details);
    }

    protected StackflowException(ErrorCode code, String message) {
        this(code, message, List.of(), null);
    }

    /** The error code; it decides the HTTP status. */
    public ErrorCode code() {
        return code;
    }

    /** Details of the error; empty, never {@code null}. */
    public List<ErrorDetail> details() {
        return details;
    }
}
