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

/**
 * The request was processed, but the result is not valid (422 {@code UNPROCESSABLE_RESULT}).
 *
 * <p>Special case (DISENO_CLASES_REST §3.8): the response body is not an {@code ErrorDTO} but the
 * complete result (for example a {@code RagResponseDTO} with {@code valid=false}), so the client can
 * see what went wrong. The domain does not know the DTO types, so the result is an {@code Object}.</p>
 */
public class UnprocessableResultException extends StackflowException {

    private static final long serialVersionUID = 1L;

    private final transient Object result;

    public UnprocessableResultException(String message, Object result) {
        super(ErrorCode.UNPROCESSABLE_RESULT, message);
        this.result = result;
    }

    /** The complete result to send back as the 422 body; may be {@code null}. */
    public Object result() {
        return result;
    }
}
