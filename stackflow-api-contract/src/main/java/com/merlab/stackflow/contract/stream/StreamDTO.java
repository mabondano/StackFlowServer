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
package com.merlab.stackflow.contract.stream;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * A stream ({@code /streams}, StreamProcessor; new table {@code streams}): points come in from a source, are cut
 * into windows ({@link WindowSpecDTO}) and each window runs a pipeline. Streams are not jobs: they run until
 * stopped.
 *
 * <p>Used in requests and responses. {@code POST /streams} and {@code PUT /streams/{id}} read {@code name},
 * {@code description}, {@code sourceType}, {@code window}, {@code pipelineId} and {@code retentionDays}; a
 * running stream must be stopped before it is changed (409). {@code state} changes only with
 * {@code POST /streams/{id}/start} and {@code /stop}, or when the stream fails.</p>
 *
 * <p>Sources: {@code REST} = {@code POST /streams/{id}/events}; {@code WEBSOCKET} =
 * {@code /ws/streams/{id}/ingest}; {@code JMS} = the stream queue in WildFly. Live market sources come with
 * group I4.</p>
 *
 * <p>Example: {@code {"id":3,"name":"EURUSD ticks","sourceType":"WEBSOCKET","window":{"type":"SLIDING",
 * "unit":"MILLISECONDS","size":3600000,"slide":60000},"pipelineId":9,"retentionDays":30,"state":"RUNNING",
 * "createdAt":"2026-12-05T12:00:00Z"}}</p>
 *
 * @param id            stream id; {@code null} in a request
 * @param name          name, at most 150 characters
 * @param description   free text, at most 4000 characters; optional
 * @param sourceType    {@code REST}, {@code WEBSOCKET} or {@code JMS}
 * @param window        how points are cut into windows
 * @param pipelineId    pipeline run on each window; its first step loads the window
 * @param retentionDays days the window results are kept, 1 to {@value #MAX_RETENTION_DAYS}; optional,
 *                      {@value #DEFAULT_RETENTION_DAYS} when missing
 * @param state         {@code CREATED}, {@code RUNNING}, {@code STOPPED} or {@code FAILED}; only in responses
 * @param createdAt     when it was created (ISO-8601); only in responses
 */
public record StreamDTO(
        @Positive Long id,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 4_000) String description,
        @NotBlank @Pattern(regexp = SOURCE_TYPE_PATTERN) String sourceType,
        @NotNull @Valid WindowSpecDTO window,
        @NotNull @Positive Long pipelineId,
        @Min(1) @Max(MAX_RETENTION_DAYS) Integer retentionDays,
        @Pattern(regexp = STATE_PATTERN) String state,
        String createdAt) {

    /** Where a stream's points come from. */
    public static final String SOURCE_TYPE_PATTERN = "REST|WEBSOCKET|JMS";

    /** States of a stream (I1.3). */
    public static final String STATE_PATTERN = "CREATED|RUNNING|STOPPED|FAILED";

    /** Days results are kept when not given. */
    public static final int DEFAULT_RETENTION_DAYS = 7;

    /** Longest retention: about ten years. */
    public static final int MAX_RETENTION_DAYS = 3_650;

    /** A request body with only the fields a client sets. */
    public static StreamDTO request(String name, String sourceType, WindowSpecDTO window, Long pipelineId,
            Integer retentionDays) {
        return new StreamDTO(null, name, null, sourceType, window, pipelineId, retentionDays, null, null);
    }

    /** {@code retentionDays}, or {@link #DEFAULT_RETENTION_DAYS} when not given. */
    public int retentionDaysOrDefault() {
        return retentionDays == null ? DEFAULT_RETENTION_DAYS : retentionDays;
    }

    /** Whether the stream is processing points. */
    public boolean running() {
        return "RUNNING".equals(state);
    }
}
