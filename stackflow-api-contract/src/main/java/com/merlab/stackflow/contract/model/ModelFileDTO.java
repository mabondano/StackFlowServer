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

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * A file of a model ({@code /models/{id}/files}; table {@code model_files} of v1): the trained weights or
 * parameters of one version, or an export.
 *
 * <p>v2 does not keep the bytes in the database: the file is a stored file ({@code /files}, {@code StoredFileDTO})
 * and this record links it to the model. Training saves one automatically; a client can also attach one it
 * uploaded first: {@code POST /models/{id}/files} with {@code fileId}, {@code format} and optionally
 * {@code version}. The bytes are downloaded with {@code GET /files/{fileId}/content}.</p>
 *
 * <p>Example: {@code {"id":11,"modelId":2,"version":3,"format":"json","fileId":"f-81c2","sizeBytes":5120,
 * "createdAt":"2026-12-05T12:00:00Z"}}</p>
 *
 * @param id        link id; {@code null} in a request
 * @param modelId   model; only in responses (it is in the path)
 * @param version   model version the file belongs to; optional (latest when missing)
 * @param format    file format in lower case, e.g. {@code json}, {@code onnx}, {@code safetensors}, {@code gguf};
 *                  at most 50 characters
 * @param fileId    id of the stored file
 * @param sizeBytes size in bytes; only in responses
 * @param createdAt when it was linked (ISO-8601); only in responses
 */
public record ModelFileDTO(
        @Positive Long id,
        @Positive Long modelId,
        @Min(1) Integer version,
        @NotBlank @Size(max = 50) @Pattern(regexp = "[a-z0-9][a-z0-9._-]*") String format,
        @NotBlank @Size(max = 64) String fileId,
        @PositiveOrZero Long sizeBytes,
        String createdAt) {

    /** A request body that attaches an uploaded file to the latest version. */
    public static ModelFileDTO attach(String fileId, String format) {
        return new ModelFileDTO(null, null, null, format, fileId, null, null);
    }
}
