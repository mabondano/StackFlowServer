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
package com.merlab.stackflow.domain.monitor;

import com.merlab.stackflow.domain.health.HealthState;
import java.util.Map;
import java.util.Objects;

/**
 * A part of the installation (K2.1).
 *
 * @param version    {@code null} if it is unknown
 * @param detail     why it is not {@code UP}; otherwise {@code null}
 * @param properties settings that everybody may see, never a password or a key
 */
public record Component(String name, Kind kind, HealthState state, String version, String detail,
        Map<String, String> properties) {

    /** In the order of the list. */
    public enum Kind {
        DATABASE, ENGINE, STORAGE, MESSAGING, PLUGIN
    }

    public Component {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(state, "state");
        properties = properties == null ? Map.of() : Map.copyOf(properties);
    }
}
