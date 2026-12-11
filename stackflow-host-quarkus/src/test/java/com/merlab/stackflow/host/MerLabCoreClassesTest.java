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
package com.merlab.stackflow.host;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.signals.rpn.RPNEngine;
import io.quarkus.test.junit.QuarkusTest;
import java.io.IOException;
import java.net.JarURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarFile;
import org.junit.jupiter.api.Test;

/**
 * Every class of MerLabCore loads in the running server with everything it needs (E1.6, DA-008). If a library were
 * missing or had the wrong version, this test names the classes that no longer work.
 */
@QuarkusTest
class MerLabCoreClassesTest {

    /** Loads its native library as soon as it is used; the DLL comes in step E16.8. */
    private static final String NEEDS_THE_DLL = "com.merlab.signals.examples.TestDLL";

    @Test
    void everyClassOfMerLabCoreLoadsInTheServer() throws IOException {
        ClassLoader server = RPNEngine.class.getClassLoader();
        List<String> names = classNames(server);
        List<String> broken = new ArrayList<>();
        for (String name : names) {
            try {
                Class<?> type = Class.forName(name, !name.equals(NEEDS_THE_DLL), server);
                type.getDeclaredConstructors();
                type.getDeclaredMethods();
                type.getDeclaredFields();
            } catch (ClassNotFoundException | LinkageError ex) {
                broken.add(name + ": " + ex);
            }
        }
        assertEquals(List.of(), broken);
        assertTrue(names.size() >= 955, names.size() + " classes; MerLabCore 0.1.0 (01bc0fa) has 955");
    }

    private static List<String> classNames(ClassLoader server) throws IOException {
        URL known = server.getResource(RPNEngine.class.getName().replace('.', '/') + ".class");
        JarURLConnection connection = (JarURLConnection) known.openConnection();
        connection.setUseCaches(false);
        try (JarFile jar = connection.getJarFile()) {
            return jar.stream().map(entry -> entry.getName())
                    .filter(name -> name.endsWith(".class") && !name.equals("module-info.class"))
                    .map(name -> name.substring(0, name.length() - ".class".length()).replace('/', '.'))
                    .toList();
        }
    }
}
