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
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.Map;

/**
 * A signal without its samples ({@code /signals}, table {@code signals}): used in requests and responses.
 * The samples are read page by page with {@code GET /signals/{id}/data} ({@link SignalDataPageDTO}).
 *
 * <p>In {@code POST /signals} and {@code PUT /signals/{id}} the server ignores {@code id}, {@code length}
 * and {@code createdAt}. A signal is referenced on the stack as {@code signal:<id>}.</p>
 *
 * <p>Example: {@code {"id":12,"name":"voice","projectId":4,"unit":"V","sampleRate":44100.0,"length":88200,
 * "meta":{"channel":0,"sourceFile":"7"},"createdAt":"2026-12-05T12:00:00Z"}}</p>
 *
 * @param id          signal id; {@code null} in a request
 * @param name        signal name, at most 150 characters
 * @param description free text; optional
 * @param projectId   project it belongs to; optional
 * @param unit        unit of the samples, e.g. {@code V}, {@code EUR}; optional, at most 50 characters
 * @param sampleRate  samples per second; {@code null} for signals without a fixed rate (e.g. trading ticks)
 * @param length      number of samples; only in responses
 * @param meta        extra information (channel, source file, column…); optional
 * @param createdAt   creation time, ISO-8601 text; only in responses
 */
public record SignalDTO(
        @Positive Long id,
        @NotBlank @Size(max = 150) String name,
        String description,
        @Positive Long projectId,
        @Size(max = 50) String unit,
        @Positive Double sampleRate,
        @PositiveOrZero long length,
        Map<String, Object> meta,
        String createdAt) {

    /** A request body with only the fields a client sets. */
    public static SignalDTO request(String name, Long projectId, String unit, Double sampleRate) {
        return new SignalDTO(null, name, null, projectId, unit, sampleRate, 0, null, null);
    }
}
