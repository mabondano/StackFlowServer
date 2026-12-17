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

/**
 * A plugin. Its class has a constructor without parameters and implements {@link OperationPlugin},
 * {@link ImporterPlugin} or both. The manifest of the jar says which class it is:
 *
 * <pre>
 * Stackflow-Plugin-Name: example
 * Stackflow-Plugin-Version: 1.0.0
 * Stackflow-Plugin-Class: com.example.ExamplePlugin
 * Stackflow-Plugin-Kinds: OPERATION IMPORTER
 * </pre>
 *
 * <p>It sees the JDK, this package, {@code com.merlab.stackflow.domain} and its own jar, nothing else. Libraries it
 * needs must be unpacked inside the jar.</p>
 */
public interface StackflowPlugin {

    /** Called once when the plugin is enabled, before anything else. If it fails, the plugin is not enabled. */
    default void start(PluginContext context) {
    }

    /** Called when it is disabled or the server stops. A calculation that already runs may still end after it. */
    default void stop() {
    }
}
