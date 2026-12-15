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
package com.merlab.stackflow.contract.pipeline;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Data that a run has used, with its fingerprint (DISENO_GSM §5). Response only. Two runs with the same fingerprint have
 * used the same data.
 *
 * <p>Example: {@code {"ref":"signal:12","sha256":"9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08"}}</p>
 *
 * @param ref    the stored data
 * @param sha256 SHA-256 of its values, shape and metadata, without its name: 64 hexadecimal digits
 */
public record RunDataDTO(
        @NotBlank String ref,
        @NotNull @Pattern(regexp = "[0-9a-f]{64}") String sha256) {
}
