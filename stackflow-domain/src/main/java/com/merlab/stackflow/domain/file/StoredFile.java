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
package com.merlab.stackflow.domain.file;

import java.time.Instant;

/**
 * A stored file (DISENO_REVISION_3 §6): its bytes are on disk, this is what the database knows about them.
 *
 * @param id the id, as text
 * @param fileName the name it had when it arrived, without folders
 * @param mediaType such as {@code audio/wav}
 * @param sizeBytes the size
 * @param sha256 the SHA-256 of the bytes, 64 small hexadecimal digits
 * @param createdAt when it was stored
 * @param origin {@code UPLOAD}, {@code EXPORT} or {@code JOB}
 * @param owner the username of its owner, or {@code null}
 */
public record StoredFile(String id, String fileName, String mediaType, long sizeBytes, String sha256,
        Instant createdAt, String origin, String owner) {
}
