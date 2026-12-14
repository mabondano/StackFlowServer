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
package com.merlab.stackflow.storage.importer;

import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Set;

/**
 * Turns the bytes of a file into a signal or a dataset (F3, DISENO_REVISION_3 §6). Pure Java: reading a file is not
 * an algorithm of MerLabCore.
 */
public interface FileImporter {

    /** Options every import takes: what the new signal or dataset is called and where it belongs. */
    Set<String> COMMON_OPTIONS = Set.of("name", "projectId");

    boolean supports(ImportFormat format);

    /** The options of this format besides {@link #COMMON_OPTIONS}; any other gives 400. */
    Set<String> options();

    /**
     * Reads the file.
     *
     * @param target {@code SIGNAL} or {@code DATASET}
     * @param options the options of the import, already checked against {@link #options()}
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException if the file or an option is wrong
     */
    StackElement read(InputStream content, ElementType target, Map<String, Object> options) throws IOException;
}
