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
package com.merlab.stackflow.domain.rag;

import java.util.Objects;

/**
 * A stored file for a draft, and where it lies among the others.
 *
 * @param fileId its id
 * @param path   with its folders, such as {@code pumps/a.md}; {@code null} for only the name of the file
 */
public record RagUpload(String fileId, String path) {

    public RagUpload {
        Objects.requireNonNull(fileId, "fileId");
    }
}
