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
package com.merlab.stackflow.contract.file;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Metadata of a stored file (WAV, image, CSV, HDF5…): the response of {@code POST /files} (multipart upload)
 * and of {@code GET /files} and {@code GET /files/{id}} (DISENO_REVISION_2 §6, {@code StoredFile}).
 *
 * <p>The bytes live on disk under {@code stackflow.storage.dir} and are downloaded from
 * {@code GET /files/{id}/content}; this DTO never carries them. A file is turned into a signal or dataset with
 * {@code POST /signals/import} or {@code POST /datasets/import}.</p>
 *
 * <p>Example: {@code {"id":"7","fileName":"voice.wav","mediaType":"audio/wav","sizeBytes":352844,
 * "sha256":"9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08","createdAt":"2026-12-05T12:00:00Z",
 * "origin":"UPLOAD"}}</p>
 *
 * @param id        file id, as in {@code file:7} refs and {@code /files/{id}}
 * @param fileName  original name, without any directory; at most 255 characters
 * @param mediaType media type, e.g. {@code audio/wav}, {@code image/png}, {@code text/csv}
 * @param sizeBytes size of the content in bytes
 * @param sha256    SHA-256 of the content, 64 lowercase hex digits (to detect duplicates and corruption)
 * @param createdAt when it was stored, ISO-8601 text
 * @param origin    how it got here: {@code UPLOAD} (a client sent it), {@code EXPORT} (a dataset or signal
 *                  export) or {@code JOB} (written by a job, e.g. a RAG export or a model file)
 */
public record StoredFileDTO(
        @NotBlank String id,
        @NotBlank @Size(max = 255) @Pattern(regexp = "[^/\\\\]+") String fileName,
        @NotBlank @Size(max = 255) @Pattern(regexp = "[a-z0-9.+-]+/[a-zA-Z0-9.+-]+") String mediaType,
        @PositiveOrZero long sizeBytes,
        @NotBlank @Pattern(regexp = "[0-9a-f]{64}") String sha256,
        @NotBlank String createdAt,
        @NotBlank @Pattern(regexp = "UPLOAD|EXPORT|JOB") String origin) {
}
