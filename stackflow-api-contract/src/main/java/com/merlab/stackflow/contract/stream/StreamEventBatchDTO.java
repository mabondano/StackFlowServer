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
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * A batch of points for a stream: body of {@code POST /streams/{id}/events} (an API key is allowed) and each
 * message of {@code /ws/streams/{id}/ingest}.
 *
 * <p>Points are taken in the order given. A batch is accepted whole or not at all: an invalid point rejects the
 * batch (400), and a stream that is not {@code RUNNING}, or has another
 * {@code sourceType}, gives 409. The server answers {@code 202}: the windows
 * run later. If the stream's buffer is full, its drop policy (I1.2) applies.</p>
 *
 * <p>Example: {@code {"points":[{"timestamp":1796472000000,"values":[1.0841,1.0843]},
 * {"timestamp":1796472000250,"values":[1.0842,1.0844]}]}}</p>
 *
 * @param points the points, 1 to {@value #MAX_POINTS}
 */
public record StreamEventBatchDTO(
        @NotEmpty @Size(max = MAX_POINTS) List<@NotNull @Valid StreamPointDTO> points) {

    /** Most points in one batch. */
    public static final int MAX_POINTS = 10_000;

    /** A batch of these points. */
    public static StreamEventBatchDTO of(StreamPointDTO... points) {
        return new StreamEventBatchDTO(List.of(points));
    }
}
