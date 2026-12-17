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
package com.merlab.stackflow.runtime;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** The version of a library, from the file that Maven writes into every JAR. Pure Java (R2). */
final class LibraryVersion {

    private LibraryVersion() {
    }

    /** @return {@code null} if the library is not there or does not say */
    static String of(String groupId, String artifactId) {
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        String file = "META-INF/maven/" + groupId + "/" + artifactId + "/pom.properties";
        try (InputStream in = (loader == null ? LibraryVersion.class.getClassLoader() : loader).getResourceAsStream(file)) {
            if (in == null) {
                return null;
            }
            Properties properties = new Properties();
            properties.load(in);
            return properties.getProperty("version");
        } catch (IOException e) {
            return null;
        }
    }
}
