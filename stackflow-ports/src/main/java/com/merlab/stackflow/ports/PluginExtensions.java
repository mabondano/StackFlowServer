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
package com.merlab.stackflow.ports;

import com.merlab.stackflow.plugin.PluginImporter;
import com.merlab.stackflow.plugin.PluginOperation;
import java.util.List;

/** What the enabled plugins add (L1.4). It changes while the server runs, so ask each time. */
public interface PluginExtensions {

    /** Without plugins, for examples and tests. */
    PluginExtensions NONE = new PluginExtensions() {
        @Override
        public List<PluginOperation> operations() {
            return List.of();
        }

        @Override
        public List<PluginImporter> importers() {
            return List.of();
        }
    };

    /** Never two with the same token, and none with the token of MerLabCore. */
    List<PluginOperation> operations();

    /** Never two with the same format. */
    List<PluginImporter> importers();

    /** The operation, or {@code null}. */
    default PluginOperation operation(String token) {
        return operations().stream().filter(operation -> operation.token().equals(token)).findFirst().orElse(null);
    }
}
