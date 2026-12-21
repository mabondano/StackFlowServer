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

/**
 * Which jobs to list (D1.2, {@code GET /jobs?type=&status=&offset=&limit=}). A filter that is {@code null} does not
 * filter.
 *
 * @param type      only this kind of work
 * @param status    only this state
 * @param createdBy only the jobs of this user name
 * @param correlationId only the jobs with it, such as {@code schedule-3}
 * @param offset    position of the first job, starting at 0
 * @param limit     jobs per page, at least 1
 */
public record JobQuery(JobType type, JobStatus status, String createdBy, String correlationId, int offset, int limit) {

    /** Of every correlation id. */
    public JobQuery(JobType type, JobStatus status, String createdBy, int offset, int limit) {
        this(type, status, createdBy, null, offset, limit);
    }

    public JobQuery {
        if (offset < 0) {
            throw new IllegalArgumentException("offset must not be negative: " + offset);
        }
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be at least 1: " + limit);
        }
    }
}
