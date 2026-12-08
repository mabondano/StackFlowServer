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

/** The job has not finished yet, so its result is not available (409 {@code JOB_NOT_FINISHED}). */
public class JobNotFinishedException extends ConflictException {

    private static final long serialVersionUID = 1L;

    public JobNotFinishedException(String message) {
        super(ErrorCode.JOB_NOT_FINISHED, message);
    }
}
