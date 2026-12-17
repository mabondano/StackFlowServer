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

import com.merlab.stackflow.plugin.StackflowPlugin;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;

/**
 * The classes of one plugin. It finds the JDK, the plugin API, the domain and the jar itself, so that a plugin neither uses
 * nor disturbs the libraries of the server. This keeps things apart; it is no protection against a malicious plugin.
 */
final class PluginClassLoader extends ClassLoader {

    private static final String API = StackflowPlugin.class.getPackageName();
    private static final String DOMAIN = "com.merlab.stackflow.domain.";

    static {
        registerAsParallelCapable();
    }

    private final Map<String, byte[]> entries;

    PluginClassLoader(PluginJar jar) {
        super("plugin-" + jar.name(), ClassLoader.getPlatformClassLoader());
        this.entries = jar.entries();
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        // Not the subpackages of the API: a plugin may have its own classes there
        boolean shared = name.startsWith(DOMAIN) || name.lastIndexOf('.') == API.length() && name.startsWith(API);
        return shared ? StackflowPlugin.class.getClassLoader().loadClass(name) : super.loadClass(name, resolve);
    }

    @Override
    protected Class<?> findClass(String name) throws ClassNotFoundException {
        byte[] code = entries.get(name.replace('.', '/') + ".class");
        if (code == null) {
            throw new ClassNotFoundException(name);
        }
        return defineClass(name, code, 0, code.length);
    }

    @Override
    protected URL findResource(String name) {
        byte[] content = entries.get(name);
        if (content == null) {
            return null;
        }
        try {
            return URL.of(new URI("plugin", null, "/" + name, null), new InMemory(content));
        } catch (URISyntaxException | MalformedURLException e) {
            return null;
        }
    }

    @Override
    protected Enumeration<URL> findResources(String name) {
        URL found = findResource(name);
        return Collections.enumeration(found == null ? List.of() : List.of(found));
    }

    private static final class InMemory extends URLStreamHandler {

        private final byte[] content;

        private InMemory(byte[] content) {
            this.content = content;
        }

        @Override
        protected URLConnection openConnection(URL url) {
            return new URLConnection(url) {
                @Override
                public void connect() {
                    connected = true;
                }

                @Override
                public InputStream getInputStream() {
                    return new ByteArrayInputStream(content);
                }
            };
        }
    }
}
