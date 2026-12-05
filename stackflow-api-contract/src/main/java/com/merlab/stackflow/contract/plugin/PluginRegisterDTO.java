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
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code POST /admin/plugins} (ADMIN): registers a plugin JAR uploaded before ({@code POST /files}).
 *
 * <p>Registering is the approval: the admin gives the SHA-256 they expect, and the server registers the JAR only
 * if the stored file has exactly that checksum (409 otherwise). Only approved checksums are ever loaded (L1.3), so
 * a JAR changed after approval is not loaded. With {@code enable=true} the plugin is also loaded at once;
 * otherwise it stays {@code REGISTERED} until {@code POST /admin/plugins/{id}/enable}.</p>
 *
 * <p>Example: {@code {"fileId":"31","sha256":"9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08",
 * "enable":true}}</p>
 *
 * @param fileId id of the uploaded JAR
 * @param sha256 expected checksum, 64 lower-case hex digits
 * @param enable whether to load it at once; optional, {@code false} when missing
 */
public record PluginRegisterDTO(
        @NotBlank @Size(max = 64) String fileId,
        @NotBlank @Pattern(regexp = "[0-9a-f]{64}") String sha256,
        Boolean enable) {

    /** {@code enable}, or {@code false} when not given. */
    public boolean enableOrDefault() {
        return enable != null && enable;
    }
}
