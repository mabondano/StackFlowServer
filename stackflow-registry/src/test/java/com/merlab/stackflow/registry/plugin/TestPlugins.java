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

import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.plugin.ImporterPlugin;
import com.merlab.stackflow.plugin.OperationPlugin;
import com.merlab.stackflow.plugin.PluginContext;
import com.merlab.stackflow.plugin.PluginImporter;
import com.merlab.stackflow.plugin.PluginOperation;
import com.merlab.stackflow.plugin.StackflowPlugin;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.Attributes;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;

/** Plugins for the tests, and their jars. */
final class TestPlugins {

    private TestPlugins() {
    }

    private static PluginOperation operation(String token) {
        return new PluginOperation(token, token, "Test", 1, null, null, input -> input);
    }

    /** Works. It writes into a system property what happens to it. */
    public static class Good implements OperationPlugin, ImporterPlugin {

        @Override
        public void start(PluginContext context) {
            System.setProperty("test.plugin", "started " + context.pluginName());
        }

        @Override
        public void stop() {
            System.setProperty("test.plugin", "stopped");
        }

        @Override
        public List<PluginOperation> operations() {
            return List.of(operation("t.same"));
        }

        @Override
        public List<PluginImporter> importers() {
            return List.of(new PluginImporter() {
                @Override
                public String format() {
                    return "T";
                }

                @Override
                public Set<ElementType> targets() {
                    return Set.of(ElementType.SIGNAL);
                }

                @Override
                public StackElement read(InputStream content, ElementType target, Map<String, Object> options) {
                    return null;
                }
            });
        }
    }

    /** Wants to replace an operation of MerLabCore. */
    public static class Greedy implements OperationPlugin {

        @Override
        public List<PluginOperation> operations() {
            return List.of(operation("fft"));
        }
    }

    /** Its token is a number. */
    public static class Number implements OperationPlugin {

        @Override
        public List<PluginOperation> operations() {
            return List.of(operation("1e3"));
        }
    }

    /** Looks for a class of the server that plugins must not see. */
    public static class Curious implements OperationPlugin {

        @Override
        public void start(PluginContext context) {
            try {
                Class.forName("com.merlab.stackflow.storage.dao.PluginDao");
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException("not visible", e);
            }
        }

        @Override
        public List<PluginOperation> operations() {
            return List.of();
        }
    }

    /** Neither operations nor importers. */
    public static class Nothing implements StackflowPlugin {
    }

    static byte[] jar(String name, Class<?> plugin, String kinds) throws IOException {
        Manifest manifest = new Manifest();
        Attributes entries = manifest.getMainAttributes();
        entries.put(Attributes.Name.MANIFEST_VERSION, "1.0");
        if (name != null) {
            entries.putValue("Stackflow-Plugin-Name", name);
        }
        entries.putValue("Stackflow-Plugin-Version", "1.0");
        entries.putValue("Stackflow-Plugin-Class", plugin.getName());
        entries.putValue("Stackflow-Plugin-Kinds", kinds);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (JarOutputStream jar = new JarOutputStream(bytes, manifest)) {
            for (Class<?> one : List.of(TestPlugins.class, plugin)) {
                add(jar, one.getName().replace('.', '/') + ".class");
            }
            if (plugin == Good.class) {
                add(jar, plugin.getName().replace('.', '/') + "$1.class");
            }
        }
        return bytes.toByteArray();
    }

    private static void add(JarOutputStream jar, String path) throws IOException {
        jar.putNextEntry(new ZipEntry(path));
        try (InputStream code = TestPlugins.class.getResourceAsStream("/" + path)) {
            code.transferTo(jar);
        }
        jar.closeEntry();
    }
}
