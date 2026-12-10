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
package com.merlab.stackflow.domain.job;

import java.util.Objects;

/**
 * What a handler returns when the work is over (D1.2): a value, or the reason of the failure.
 *
 * @param success      {@code true} if the work succeeded
 * @param value        output, its shape depends on the {@link JobType}; may be {@code null}, always is for a failure
 * @param errorCode    code of the failure, for example {@code UPSTREAM_TIMEOUT}; {@code null} for a success
 * @param errorMessage reason for people; {@code null} for a success
 */
public record JobResult(boolean success, Object value, String errorCode, String errorMessage) {

    public JobResult {
        if (success && (errorCode != null || errorMessage != null)) {
            throw new IllegalArgumentException("A success has no error");
        }
        if (!success) {
            Objects.requireNonNull(errorCode, "errorCode");
            if (value != null) {
                throw new IllegalArgumentException("A failure has no value");
            }
        }
    }

    public static JobResult success(Object value) {
        return new JobResult(true, value, null, null);
    }

    public static JobResult failure(String errorCode, String errorMessage) {
        return new JobResult(false, null, errorCode, errorMessage);
    }
}
