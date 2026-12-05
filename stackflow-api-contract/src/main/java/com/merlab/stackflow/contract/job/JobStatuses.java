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
package com.merlab.stackflow.contract.job;

import java.util.List;

/**
 * The states of a job (DISENO_CLASES_REST §4.1).
 *
 * <p>{@code PENDING → RUNNING → COMPLETED | FAILED}; a cancel request moves {@code PENDING} straight to
 * {@code CANCELLED} and {@code RUNNING} to {@code CANCELLING}. {@link #FINAL} states never change again and
 * are the only ones for which {@code GET /jobs/{jobId}/result} answers 200 (otherwise 409).</p>
 */
public final class JobStatuses {

    public static final String PENDING = "PENDING";
    public static final String RUNNING = "RUNNING";
    public static final String CANCELLING = "CANCELLING";
    public static final String COMPLETED = "COMPLETED";
    public static final String FAILED = "FAILED";
    public static final String CANCELLED = "CANCELLED";

    /** All states, in lifecycle order. */
    public static final List<String> ALL = List.of(PENDING, RUNNING, CANCELLING, COMPLETED, FAILED, CANCELLED);

    /** States a job never leaves. */
    public static final List<String> FINAL = List.of(COMPLETED, FAILED, CANCELLED);

    /** Regular expression that accepts exactly one state; must match {@link #ALL} (checked by a test). */
    public static final String PATTERN = "PENDING|RUNNING|CANCELLING|COMPLETED|FAILED|CANCELLED";

    private JobStatuses() {
    }

    /** Whether {@code status} is one of the {@link #FINAL} states. */
    public static boolean isFinal(String status) {
        return status != null && FINAL.contains(status);
    }
}
