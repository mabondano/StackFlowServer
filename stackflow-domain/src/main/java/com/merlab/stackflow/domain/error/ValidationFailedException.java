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

/** The request breaks a validation rule (400 {@code VALIDATION_FAILED}); one detail per field. */
public class ValidationFailedException extends StackflowException {

    private static final long serialVersionUID = 1L;

    public ValidationFailedException(String message, List<ErrorDetail> details) {
        super(ErrorCode.VALIDATION_FAILED, message, details, null);
    }

    public ValidationFailedException(String message) {
        this(message, List.of());
    }
}
