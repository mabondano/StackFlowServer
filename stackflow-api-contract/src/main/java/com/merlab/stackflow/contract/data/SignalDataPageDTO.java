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
package com.merlab.stackflow.contract.data;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * One page of the samples of a signal: {@code GET /signals/{id}/data?offset=&limit=}.
 *
 * <p>Samples are not list items, so their page size has its own limits: default {@value #DEFAULT_LIMIT},
 * at most {@value #MAX_LIMIT} per page (the server reads them in chunks to keep memory bounded). Signals
 * without a fixed {@code sampleRate} also return the {@code timestamps} of the samples (ISO-8601 text, same
 * length as {@code values}).</p>
 *
 * <p>Example: {@code {"signalId":12,"offset":0,"limit":4,"total":88200,"values":[0.0,0.12,0.25,0.31]}}</p>
 *
 * @param signalId   signal id
 * @param offset     index of the first sample in this page
 * @param limit      page size that was asked for
 * @param total      number of samples of the whole signal
 * @param values     the samples, at most {@code limit}
 * @param timestamps time of each sample, for signals without a fixed rate; otherwise {@code null}
 */
public record SignalDataPageDTO(
        @Positive long signalId,
        @PositiveOrZero long offset,
        @Min(1) @Max(MAX_LIMIT) int limit,
        @PositiveOrZero long total,
        @NotNull @Size(max = MAX_LIMIT) List<@NotNull Double> values,
        @Size(max = MAX_LIMIT) List<@NotNull String> timestamps) {

    /** Page size used when the request does not give one. */
    public static final int DEFAULT_LIMIT = 10_000;

    /** Largest page of samples a client may request. */
    public static final int MAX_LIMIT = 100_000;

    /** Whether there are samples after this page. */
    public boolean hasMore() {
        return offset + (values == null ? 0 : values.size()) < total;
    }
}
