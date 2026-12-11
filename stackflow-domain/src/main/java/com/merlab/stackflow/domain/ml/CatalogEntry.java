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
package com.merlab.stackflow.domain.ml;

import java.util.List;
import java.util.Objects;

/**
 * One entry of the catalog of MerLabCore (E4.1).
 *
 * @param id          full name of the class; for a demo its key, such as {@code KMeans}
 * @param kind        what it is
 * @param aliases     other names that find it
 * @param name        readable name
 * @param category    group used for filtering
 * @param description what it does
 * @param status      {@code IMPLEMENTED}, {@code INFRASTRUCTURE_ONLY} or {@code EXPERIMENTAL}
 * @param parameters  names of the parameters a run may set
 * @param executable  whether this server can run it
 */
public record CatalogEntry(String id, Kind kind, List<String> aliases, String name, String category,
        String description, String status, List<String> parameters, boolean executable) {

    /** The three lists of the catalog; every entry is in exactly one of them. */
    public enum Kind {
        /** Calculates something with the data of the user. */
        ALGORITHM,
        /** Helps the algorithms: data, interfaces, drawing, storing. */
        COMPONENT,
        /** Shows how an algorithm works, always with its own data. */
        EXAMPLE
    }

    public CatalogEntry {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(status, "status");
        aliases = List.copyOf(aliases);
        parameters = List.copyOf(parameters);
    }
}
