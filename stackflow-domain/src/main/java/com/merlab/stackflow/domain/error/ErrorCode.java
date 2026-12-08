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
 * Stable, machine-readable error codes of StackFlowServer, each with its HTTP status
 * (DISENO_CLASES_REST §3.8; Revisión 3 §8).
 *
 * <p>The name travels to the client as {@code ErrorDTO.code}, so names never change once released.
 * Every {@code StackflowException} carries one of these codes; the exception mapper takes the
 * HTTP status from {@link #httpStatus()}.</p>
 */
public enum ErrorCode {

    /** The request is malformed or breaks a validation rule. */
    VALIDATION_FAILED(400),
    /** No valid login token or API key. */
    UNAUTHORIZED(401),
    /** Logged in, but the role does not allow this call. */
    FORBIDDEN(403),
    /** The addressed resource does not exist. */
    NOT_FOUND(404),
    /** The request conflicts with the current state (for example a duplicate name). */
    CONFLICT(409),
    /** The job has not finished yet, so its result is not available. */
    JOB_NOT_FINISHED(409),
    /** The algorithm is listed but cannot be run ({@code executable=false}). */
    ALGORITHM_NOT_EXECUTABLE(409),
    /** The configured component does not support this function (for example memory kept in RAM). */
    CAPABILITY_NOT_SUPPORTED(409),
    /** The operation is not allowed in this case. */
    OPERATION_NOT_ALLOWED(409),
    /** The request was processed, but the result is not valid. */
    UNPROCESSABLE_RESULT(422),
    /** Unexpected error inside the server. */
    INTERNAL_ERROR(500),
    /** An engine is installed but cannot be reached right now. */
    ENGINE_UNAVAILABLE(503),
    /** An optional engine (PegasusRAG, ModelForge, ...) is not part of this build; the detail names it. */
    ENGINE_NOT_INSTALLED(503),
    /** An upstream system did not answer in time. */
    UPSTREAM_TIMEOUT(504);

    private final int httpStatus;

    ErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    /** HTTP status of the response for this code. */
    public int httpStatus() {
        return httpStatus;
    }
}
