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
package com.merlab.stackflow.plugin;

import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Set;

/** A file format of a plugin. Several threads may use it at the same time. */
public interface PluginImporter {

    /** Its name in the request: capital letters, digits and {@code _}, such as {@code LINES}. */
    String format();

    /** What it can make: {@code SIGNAL}, {@code DATASET} or both. */
    Set<ElementType> targets();

    /** The options it knows besides {@code name} and {@code projectId}; any other gives 400. */
    default Set<String> options() {
        return Set.of();
    }

    /**
     * Reads the file.
     *
     * @param content closed by the server
     * @param target  one of {@link #targets()}
     * @param options as they came in the request
     * @return an element of the type {@code target} with its values
     * @throws IllegalArgumentException if the file or an option is wrong: its message goes to the user
     */
    StackElement read(InputStream content, ElementType target, Map<String, Object> options) throws IOException;
}
