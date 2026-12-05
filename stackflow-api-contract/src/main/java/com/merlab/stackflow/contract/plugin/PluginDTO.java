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
package com.merlab.stackflow.contract.plugin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * A registered plugin ({@code /admin/plugins}, ADMIN; new table {@code plugins}). Response only. A plugin adds
 * operations ({@code OPERATION}: they appear in {@code /operations} with {@code source=PLUGIN}) or import formats
 * ({@code IMPORTER}); it never replaces MerLabCore.
 *
 * <p>States: {@code REGISTERED} (approved, not loaded), {@code ENABLED} (loaded), {@code DISABLED} (unloaded, can
 * be enabled again), {@code FAILED} (loading failed; {@code message} says why). {@code DELETE
 * /admin/plugins/{id}} unloads and removes it. {@code name}, {@code version}, {@code kinds} and {@code provides}
 * come from the plugin itself once it has been read.</p>
 *
 * <p>Example: {@code {"id":3,"name":"trading-indicators","version":"1.0.0","kinds":["OPERATION"],
 * "provides":["rsi","macd"],"fileName":"trading-indicators-1.0.0.jar",
 * "sha256":"9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08","state":"ENABLED",
 * "registeredAt":"2026-12-05T12:00:00Z"}}</p>
 *
 * @param id           plugin id
 * @param name         plugin name, at most 100 characters
 * @param version      plugin version, at most 50 characters; optional
 * @param kinds        what it adds: {@code OPERATION} and/or {@code IMPORTER}
 * @param provides     operation tokens or import formats it adds; empty until loaded
 * @param fileName     name of the JAR
 * @param sha256       approved checksum
 * @param state        {@code REGISTERED}, {@code ENABLED}, {@code DISABLED} or {@code FAILED}
 * @param message      why it failed, at most 500 characters; optional
 * @param registeredAt when it was registered (ISO-8601)
 */
public record PluginDTO(
        @NotNull @Positive Long id,
        @NotBlank @Size(max = 100) String name,
        @Size(max = 50) String version,
        @NotEmpty List<@NotNull @Pattern(regexp = "OPERATION|IMPORTER") String> kinds,
        @NotNull List<@NotBlank String> provides,
        @NotBlank String fileName,
        @NotBlank @Pattern(regexp = "[0-9a-f]{64}") String sha256,
        @NotBlank @Pattern(regexp = "REGISTERED|ENABLED|DISABLED|FAILED") String state,
        @Size(max = 500) String message,
        @NotBlank String registeredAt) {

    /** Whether the plugin is loaded and its operations or formats can be used. */
    public boolean active() {
        return "ENABLED".equals(state);
    }
}
