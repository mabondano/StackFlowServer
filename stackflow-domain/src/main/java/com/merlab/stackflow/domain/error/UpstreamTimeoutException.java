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

import java.util.Objects;

/** An upstream system did not answer in time (504 {@code UPSTREAM_TIMEOUT}). */
public class UpstreamTimeoutException extends StackflowException {

    private static final long serialVersionUID = 1L;

    private final String upstream;

    public UpstreamTimeoutException(String upstream, String message, Throwable cause) {
        super(ErrorCode.UPSTREAM_TIMEOUT, message, null, cause);
        this.upstream = Objects.requireNonNull(upstream, "upstream");
    }

    /** Name of the upstream system, for example {@code modelforge}. */
    public String upstream() {
        return upstream;
    }
}
