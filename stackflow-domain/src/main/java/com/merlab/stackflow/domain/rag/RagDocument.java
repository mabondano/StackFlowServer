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

import java.io.InputStream;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * A file for PegasusRAG to index (J4.4).
 *
 * @param name      its name; it appears in the sources of the answers
 * @param sizeBytes its size
 * @param content   opens its bytes; whoever reads them closes them
 */
public record RagDocument(String name, long sizeBytes, Supplier<InputStream> content) {

    public RagDocument {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(content, "content");
    }
}
