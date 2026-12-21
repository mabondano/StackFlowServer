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
package com.merlab.stackflow.adapter.jakarta.error;

import com.merlab.stackflow.domain.error.ErrorCode;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.StackflowException;
import java.util.ArrayList;
import java.util.List;

/**
 * Decides how much an error response tells the client (DISENO_CLASES_REST §3.8). Pure Java (R8).
 *
 * <ul>
 *   <li>{@link #PROD}: the message of a {@link StackflowException} is shown (it is written for the
 *       client); an unexpected error only says "internal error" plus the correlation id. No exception
 *       names, no stack trace.</li>
 *   <li>{@link #DEV}: also the exception class and the chain of causes, to debug faster.</li>
 * </ul>
 *
 * <p>The exception mapper (B2.4) picks the policy from the Quarkus profile.</p>
 */
public final class ErrorDetailPolicy {

    /** Production: no internals in the response. */
    public static final ErrorDetailPolicy PROD = new ErrorDetailPolicy(false);

    /** Development ({@code %dev}): exception class and causes as extra details. */
    public static final ErrorDetailPolicy DEV = new ErrorDetailPolicy(true);

    /** Message of an unexpected error in production. */
    static final String INTERNAL_ERROR_MESSAGE =
            "Internal server error. Quote the correlationId to find the cause in the server log.";

    private static final int MAX_CAUSES = 5;

    private final boolean dev;

    private ErrorDetailPolicy(boolean dev) {
        this.dev = dev;
    }

    /** {@code true} in development: add the internal details of {@link #internalDetails(Throwable)}. */
    public boolean includeDetails() {
        return dev;
    }

    /** The message for the client. */
    public String message(Throwable error, ErrorCode code) {
        if (error instanceof StackflowException && !isBlank(error.getMessage())) {
            return error.getMessage();
        }
        if (code == ErrorCode.INTERNAL_ERROR && !dev) {
            return INTERNAL_ERROR_MESSAGE;
        }
        return isBlank(error.getMessage()) ? code.name() : error.getMessage();
    }

    /**
     * Internal details for development: the exception class and up to five causes.
     * Empty in production, and for our own errors, such as a wrong password.
     */
    public List<ErrorDetail> internalDetails(Throwable error) {
        if (!dev || error instanceof StackflowException) { // its own message and details say it all
            return List.of();
        }
        List<ErrorDetail> details = new ArrayList<>();
        details.add(new ErrorDetail("exception", error.getClass().getName()));
        Throwable cause = error.getCause();
        for (int i = 0; cause != null && cause != error && i < MAX_CAUSES; i++) {
            details.add(new ErrorDetail("cause", cause.getClass().getName() + ": " + cause.getMessage()));
            cause = cause.getCause();
        }
        return details;
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
