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
package com.merlab.stackflow.storage.file;

import com.merlab.stackflow.domain.file.StoredFile;
import java.io.InputStream;
import java.util.List;

/**
 * Keeps files (F1.2): the bytes on disk under {@code stackflow.storage.dir}, named by their SHA-256, and the metadata
 * in {@code stored_files}. The name of a file never becomes a path.
 */
public interface FileStorageService {

    /**
     * Stores a file that a user uploads.
     *
     * @param content the bytes; read to the end, not closed
     * @param fileName the name of the file; folders in front of it are dropped
     * @param mediaType such as {@code audio/wav}; {@code application/octet-stream} if empty
     * @param owner the username
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException if the name, the type or the size is wrong
     */
    StoredFile store(InputStream content, String fileName, String mediaType, String owner);

    /** The file. @throws com.merlab.stackflow.domain.error.NotFoundException if there is none */
    StoredFile find(long id);

    /** Whether {@link #find} would find it, for a caller that goes on without it (GSM5.2). */
    boolean exists(long id);

    /** The bytes of the file; the caller closes them. */
    InputStream open(long id);

    /** The files of one user, or of all users if {@code owner} is {@code null}, ordered by id. */
    List<StoredFile> list(String owner);

    /** Deletes the file; its bytes go when no other file has the same ones. */
    void delete(long id);
}
