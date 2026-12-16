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
package com.merlab.stackflow.contract.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Response of {@code GET /modelforge/status}: whether the remote ModelForge (Mac mini) can be used.
 *
 * <p>This endpoint always answers 200, even without the {@code modelforge} profile, so a client can ask before
 * training: {@code installed=false} means the server was built without the adapter or does not
 * know the address (other ModelForge calls give
 * 503 {@code ENGINE_NOT_INSTALLED}); {@code reachable=false} means the adapter is there but the Mac mini did not
 * answer. {@code version} and {@code queue} come from ModelForge, so they are only known when it is reachable.
 * The ModelForge address is never shown.</p>
 *
 * <p>Example: {@code {"installed":true,"reachable":true,"version":"0.3.1","queue":2,
 * "checkedAt":"2026-12-05T12:00:00Z"}}</p>
 *
 * @param installed whether the server has the ModelForge adapter
 * @param reachable whether ModelForge answered; {@code false} when not installed
 * @param version   ModelForge version, at most 50 characters; only when reachable
 * @param queue     trainings waiting or running on ModelForge; only when reachable
 * @param message   why it is not usable, at most 500 characters; optional
 * @param checkedAt when the check was made (ISO-8601)
 */
public record ModelForgeStatusDTO(
        boolean installed,
        boolean reachable,
        @Size(max = 50) String version,
        @PositiveOrZero Integer queue,
        @Size(max = 500) String message,
        @NotBlank String checkedAt) {

    /** The answer of a server built without the {@code modelforge} profile. */
    public static ModelForgeStatusDTO notInstalled(String checkedAt) {
        return new ModelForgeStatusDTO(false, false, null, null, "ModelForge adapter not installed", checkedAt);
    }

    /** Whether trainings can be sent now. */
    public boolean usable() {
        return installed && reachable;
    }
}
