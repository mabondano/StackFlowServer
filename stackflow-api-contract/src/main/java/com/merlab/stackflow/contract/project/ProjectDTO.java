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
package com.merlab.stackflow.contract.project;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * A project (table {@code projects}), used both in requests and in responses of {@code /projects}.
 *
 * <p>In {@code POST /projects} and {@code PUT /projects/{id}} only {@code name} and {@code description}
 * are read: the server sets {@code id}, {@code ownerId} (the current user) and {@code createdAt}.</p>
 *
 * <p>Example: {@code {"id":4,"name":"Audio filters","description":"FFT experiments","ownerId":1,
 * "createdAt":"2026-12-05T12:00:00Z"}}</p>
 *
 * @param id          project id; {@code null} in a request
 * @param name        project name, at most 150 characters
 * @param description free text; optional
 * @param ownerId     id of the user who owns the project; {@code null} in a request
 * @param createdAt   creation time as ISO-8601 text; {@code null} in a request
 */
public record ProjectDTO(
        @Positive Long id,
        @NotBlank @Size(max = 150) String name,
        String description,
        @Positive Long ownerId,
        String createdAt) {

    /** A request body with only the fields a client sets. */
    public static ProjectDTO request(String name, String description) {
        return new ProjectDTO(null, name, description, null, null);
    }
}
