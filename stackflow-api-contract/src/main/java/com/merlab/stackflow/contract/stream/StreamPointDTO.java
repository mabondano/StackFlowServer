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

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * One point of a stream, an item of {@link StreamEventBatchDTO#points()}.
 *
 * <p>{@code timestamp} is epoch milliseconds (UTC), not ISO text: points arrive at high rates and windows do
 * arithmetic on it. It is required for streams with {@code MILLISECONDS} windows (400 otherwise) and ignored
 * by {@code COUNT} windows. {@code values} holds one number per channel, e.g. one audio sample, or bid and ask,
 * or open, high, low, close and volume.</p>
 *
 * <p>Example: {@code {"timestamp":1796472000000,"values":[1.0841,1.0843]}}</p>
 *
 * @param timestamp epoch milliseconds; optional for {@code COUNT} windows
 * @param values    one value per channel, 1 to {@value #MAX_CHANNELS}
 */
public record StreamPointDTO(
        @PositiveOrZero Long timestamp,
        @NotEmpty @Size(max = MAX_CHANNELS) List<@NotNull Double> values) {

    /** Most values (channels) in one point. */
    public static final int MAX_CHANNELS = 64;

    /** A point with a timestamp. */
    public static StreamPointDTO of(long timestamp, Double... values) {
        return new StreamPointDTO(timestamp, List.of(values));
    }

    /** A point without a timestamp, for {@code COUNT} windows. */
    public static StreamPointDTO untimed(Double... values) {
        return new StreamPointDTO(null, List.of(values));
    }
}
