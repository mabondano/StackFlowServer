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

import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.stack.StackElementDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.List;
import java.util.Map;

/**
 * The result of one window of a stream: each message of {@code /ws/streams/{id}/results}, and the items of
 * {@code GET /streams/{id}/results} (kept {@code retentionDays}). Response only.
 *
 * <p>{@code windowStart} and {@code windowEnd} (exclusive) are in the window's unit: point positions for
 * {@code COUNT}, epoch milliseconds for {@code MILLISECONDS}. {@code outputs} is the stack after the pipeline
 * ran and {@code metrics} the numbers it reported; alert rules (A7.4) look at these. A failed window has
 * {@code error} instead, and the stream goes on with the next one.</p>
 *
 * <p>Example: {@code {"streamId":3,"windowIndex":118,"windowStart":1796468400000,"windowEnd":1796472000000,
 * "pointCount":14400,"metrics":{"mean":1.0842,"volatility":0.0007},"producedAt":"2026-12-05T12:00:00.120Z"}}</p>
 *
 * @param streamId    stream that produced it
 * @param windowIndex number of the window in the stream, from 0
 * @param windowStart start of the window, in its unit
 * @param windowEnd   end of the window (exclusive), in its unit
 * @param pointCount  points in the window
 * @param outputs     final stack, bottom first; optional
 * @param metrics     named numbers reported by the pipeline; optional
 * @param error       why the window failed; only then
 * @param producedAt  when the result was ready (ISO-8601)
 */
public record StreamResultDTO(
        @NotNull @Positive Long streamId,
        @PositiveOrZero long windowIndex,
        @NotNull @PositiveOrZero Long windowStart,
        @NotNull @PositiveOrZero Long windowEnd,
        @PositiveOrZero int pointCount,
        List<@NotNull @Valid StackElementDTO> outputs,
        Map<String, Double> metrics,
        @Valid ErrorDTO error,
        @NotBlank String producedAt) {

    /** Whether the pipeline ran on this window without error. */
    public boolean succeeded() {
        return error == null;
    }
}
