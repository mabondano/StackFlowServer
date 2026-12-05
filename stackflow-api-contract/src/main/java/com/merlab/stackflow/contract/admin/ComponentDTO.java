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
package com.merlab.stackflow.contract.admin;

import com.merlab.stackflow.contract.common.ComponentHealthDTO;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Map;

/**
 * One component of the installation, an item of {@code GET /admin/components} (ADMIN): MerLabCore, PegasusRAG,
 * ModelForge, the database, the file storage, JMS...
 *
 * <p>It is the admin view of a {@link ComponentHealthDTO} (same {@code name} and {@code status}, see
 * {@link #toHealth()}), with the version and some settings. {@code properties} hold settings that are safe to
 * show (e.g. the memory backend or the storage folder); passwords, keys and tokens are never put there.</p>
 *
 * <p>Example: {@code {"name":"pegasus","kind":"ENGINE","status":"UP","version":"0.9.0",
 * "properties":{"memoryBackend":"redis"},"checkedAt":"2026-12-05T12:00:00Z"}}</p>
 *
 * @param name       component name, e.g. {@code merlabcore}, {@code pegasus}, {@code database}
 * @param kind       {@code ENGINE}, {@code DATABASE}, {@code STORAGE}, {@code MESSAGING} or {@code PLUGIN}
 * @param status     {@code UP}, {@code DEGRADED}, {@code DOWN} or {@code NOT_INSTALLED}
 * @param version    version of the component; optional
 * @param detail     why it is not {@code UP}, at most 500 characters; optional
 * @param properties settings safe to show; optional
 * @param checkedAt  when it was checked (ISO-8601)
 */
public record ComponentDTO(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Pattern(regexp = "ENGINE|DATABASE|STORAGE|MESSAGING|PLUGIN") String kind,
        @NotBlank @Pattern(regexp = "UP|DEGRADED|DOWN|NOT_INSTALLED") String status,
        @Size(max = 50) String version,
        @Size(max = 500) String detail,
        Map<String, String> properties,
        @NotBlank String checkedAt) {

    /** The public health view of this component, as in {@code /health/ready}. */
    public ComponentHealthDTO toHealth() {
        return new ComponentHealthDTO(name, status, detail);
    }
}
