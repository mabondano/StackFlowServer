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
package com.merlab.stackflow.registry.plugin;

import com.merlab.stackflow.plugin.ImporterPlugin;
import com.merlab.stackflow.plugin.OperationPlugin;
import com.merlab.stackflow.plugin.PluginContext;
import com.merlab.stackflow.plugin.PluginImporter;
import com.merlab.stackflow.plugin.PluginOperation;
import com.merlab.stackflow.plugin.StackflowPlugin;
import java.util.ArrayList;
import java.util.List;

/** A plugin that runs, with what it adds. */
record LoadedPlugin(StackflowPlugin plugin, List<PluginOperation> operations, List<PluginImporter> importers) {

    /**
     * Loads the classes, starts the plugin and asks what it adds. Anything can go wrong here, because it is foreign code.
     *
     * @throws ReflectiveOperationException if its class is missing or cannot be created
     * @throws IllegalArgumentException if it is not what its manifest says
     */
    static LoadedPlugin load(PluginJar jar, PluginContext context) throws ReflectiveOperationException {
        Object created = Class.forName(jar.mainClass(), true, new PluginClassLoader(jar)).getDeclaredConstructor()
                .newInstance();
        List<String> kinds = new ArrayList<>();
        if (created instanceof ImporterPlugin) {
            kinds.add(PluginJar.IMPORTER);
        }
        if (created instanceof OperationPlugin) {
            kinds.add(PluginJar.OPERATION);
        }
        if (!kinds.equals(jar.kinds())) {
            throw new IllegalArgumentException("The manifest says " + String.join(" ", jar.kinds()) + ", but "
                    + jar.mainClass() + " is " + (kinds.isEmpty() ? "no plugin" : String.join(" ", kinds)));
        }
        StackflowPlugin plugin = (StackflowPlugin) created;
        plugin.start(context);
        try {
            return new LoadedPlugin(plugin,
                    plugin instanceof OperationPlugin some ? List.copyOf(some.operations()) : List.of(),
                    plugin instanceof ImporterPlugin some ? List.copyOf(some.importers()) : List.of());
        } catch (RuntimeException | LinkageError e) {
            plugin.stop();
            throw e;
        }
    }

    /** Tokens, then formats. */
    List<String> provides() {
        List<String> names = new ArrayList<>(operations.stream().map(PluginOperation::token).toList());
        importers.forEach(importer -> names.add(importer.format()));
        return names;
    }
}
