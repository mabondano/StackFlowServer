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

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

/**
 * How a stream cuts its incoming points into windows; each window runs the stream's pipeline once. Part of
 * {@code StreamDTO} ({@code /streams}).
 *
 * <ul>
 *   <li>{@code TUMBLING}: windows one after the other, without overlap; {@code slide} is left out (or equal to
 *       {@code size}).</li>
 *   <li>{@code SLIDING}: a new window every {@code slide}, each {@code size} long, so they overlap when
 *       {@code slide < size}; {@code slide} is required and at most {@code size}.</li>
 * </ul>
 * <p>{@code unit} says what {@code size} and {@code slide} count: {@code COUNT} = points, {@code MILLISECONDS} =
 * time by the points' timestamps. Limits: {@value #MAX_COUNT} points, {@value #MAX_MILLISECONDS} ms (7 days).
 * These cross-field rules are {@link ConsistentWindow}.</p>
 *
 * <p>Examples: {@code {"type":"TUMBLING","unit":"COUNT","size":4096}} (audio blocks) and
 * {@code {"type":"SLIDING","unit":"MILLISECONDS","size":3600000,"slide":60000}} (last hour, every minute).</p>
 *
 * @param type  {@code TUMBLING} or {@code SLIDING}
 * @param unit  {@code COUNT} or {@code MILLISECONDS}
 * @param size  length of a window, in {@code unit}
 * @param slide distance between window starts, in {@code unit}; only for {@code SLIDING}
 */
@ConsistentWindow
public record WindowSpecDTO(
        @NotBlank @Pattern(regexp = "TUMBLING|SLIDING") String type,
        @NotBlank @Pattern(regexp = "COUNT|MILLISECONDS") String unit,
        @NotNull @Positive Long size,
        @Positive Long slide) {

    /** Most points in a {@code COUNT} window. */
    public static final long MAX_COUNT = 1_000_000L;

    /** Longest {@code MILLISECONDS} window: 7 days. */
    public static final long MAX_MILLISECONDS = 604_800_000L;

    /** Windows of {@code size} points without overlap. */
    public static WindowSpecDTO tumblingCount(long size) {
        return new WindowSpecDTO("TUMBLING", "COUNT", size, null);
    }

    /** Windows of {@code sizeMillis}, a new one every {@code slideMillis}. */
    public static WindowSpecDTO slidingTime(long sizeMillis, long slideMillis) {
        return new WindowSpecDTO("SLIDING", "MILLISECONDS", sizeMillis, slideMillis);
    }

    /** {@code slide}, or {@code size} when not given (tumbling). */
    public Long slideOrSize() {
        return slide == null ? size : slide;
    }
}
