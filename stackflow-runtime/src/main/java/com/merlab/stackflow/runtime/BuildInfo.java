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
import java.io.UncheckedIOException;
import java.util.Properties;

/**
 * Version and build time of this StackFlowServer, written into {@code build.properties} by Maven
 * resource filtering. Pure Java (R2); shown by {@code GET /info}.
 *
 * @param version   application version, for example {@code 2.0.0-SNAPSHOT}; {@value #UNKNOWN} if the
 *                  file was not filtered (for example when an IDE copies resources without Maven)
 * @param buildTime build time as ISO-8601 UTC text, or {@code null} if unknown
 */
public record BuildInfo(String version, String buildTime) {

    /** Version shown when the build did not fill it in. */
    public static final String UNKNOWN = "unknown";

    private static final String RESOURCE = "build.properties";

    private static final BuildInfo CURRENT = load();

    /** The build information of the running application. */
    public static BuildInfo current() {
        return CURRENT;
    }

    static BuildInfo load() {
        Properties props = new Properties();
        try (InputStream in = BuildInfo.class.getResourceAsStream(RESOURCE)) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read " + RESOURCE, e);
        }
        return of(props.getProperty("version"), props.getProperty("buildTime"));
    }

    /** Build information from raw values; values that Maven did not fill in count as unknown. */
    static BuildInfo of(String version, String buildTime) {
        String v = filled(version);
        return new BuildInfo(v == null ? UNKNOWN : v, filled(buildTime));
    }

    private static String filled(String value) {
        return value == null || value.isBlank() || value.contains("${") ? null : value.trim();
    }
}
