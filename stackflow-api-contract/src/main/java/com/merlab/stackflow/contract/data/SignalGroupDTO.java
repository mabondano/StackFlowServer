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

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * A named group of signals ({@code /signal-groups}, tables {@code signal_groups} and
 * {@code signal_group_signals}), e.g. the channels of one recording or the instruments of one strategy.
 *
 * <p>Used in requests and responses. {@code POST} and {@code PUT /signal-groups/{id}} read only {@code name}
 * and {@code description}; members are added and removed with {@code PUT} and
 * {@code DELETE /signal-groups/{id}/signals/{signalId}}.</p>
 *
 * <p>Example: {@code {"id":2,"name":"stereo take 1","signalIds":[12,13],"createdAt":"2026-12-05T12:00:00Z"}}</p>
 *
 * @param id          group id; {@code null} in a request
 * @param name        group name, at most 150 characters
 * @param description free text; optional
 * @param signalIds   ids of the member signals; empty in a request
 * @param createdAt   creation time, ISO-8601 text; only in responses
 */
public record SignalGroupDTO(
        @Positive Long id,
        @NotBlank @Size(max = 150) String name,
        String description,
        @NotNull List<@NotNull @Positive Long> signalIds,
        String createdAt) {

    /** A request body with only the fields a client sets. */
    public static SignalGroupDTO request(String name, String description) {
        return new SignalGroupDTO(null, name, description, List.of(), null);
    }
}
