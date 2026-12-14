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

/** Swagger examples of {@code /files} (F1.3). */
public final class FileExamples {

    /** One file, as in the answer of {@code POST /files} and {@code GET /files/{id}}. */
    public static final String FILE = """
            {"id":"7","fileName":"voice.wav","mediaType":"audio/wav","sizeBytes":352844,
             "sha256":"9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08",
             "createdAt":"2026-12-14T12:00:00Z","origin":"UPLOAD"}""";

    /** {@code GET /files}: the files of the user. */
    public static final String LIST = """
            [{"id":"7","fileName":"voice.wav","mediaType":"audio/wav","sizeBytes":352844,
              "sha256":"9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08",
              "createdAt":"2026-12-14T12:00:00Z","origin":"UPLOAD"},
             {"id":"8","fileName":"spectrum.png","mediaType":"image/png","sizeBytes":18250,
              "sha256":"60303ae22b998861bce3b28f33eec1be758a213c86c93c076dbe9f558c11c752",
              "createdAt":"2026-12-14T12:05:00Z","origin":"UPLOAD"}]""";

    /** 400: no file in the form. */
    public static final String ERROR_NO_FILE = """
            {"code":"VALIDATION_FAILED","status":400,"message":"The form needs a part named file",
             "correlationId":"0f6c2d84-93a1-4e57-b2d8-6a1e9c40f735","details":[]}""";

    /** 400: the file is too large. */
    public static final String ERROR_TOO_LARGE = """
            {"code":"VALIDATION_FAILED","status":400,
             "message":"The file is larger than 104857600 bytes (stackflow.storage.maxBytes)",
             "correlationId":"8b3e5f17-2c4d-4a90-9e61-d7f0a2b58c34","details":[]}""";

    /** 404: unknown id, or the file of another user. */
    public static final String ERROR_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"File not found: 42",
             "correlationId":"c51a7e93-6d08-4b2f-a3e4-9f17b6d0c825","details":[]}""";

    private FileExamples() {
    }
}
