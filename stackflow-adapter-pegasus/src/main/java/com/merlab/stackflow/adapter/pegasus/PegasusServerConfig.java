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
package com.merlab.stackflow.adapter.pegasus;

import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.error.EngineUnavailableException;
import com.merlab.stackflow.ports.PegasusRagPort;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The folder with the configuration of PegasusRAG (J2.3). The library looks for its files there first, and then in its
 * jars; that is its own way to change them from outside.
 *
 * <p>Its profile {@code local-ollama} expects the models and the databases on {@code localhost}. Here it gets the same
 * profile with the address of the Mac mini. The passwords stay in {@code config/local-secrets.properties} of this
 * folder: this class never reads them.</p>
 *
 * @param folder the folder
 * @param ollama address of the models
 */
record PegasusServerConfig(Path folder, URI ollama) {

    private static final String PROFILE = "config/runtimes/local-ollama.yaml";
    private static final Pattern HOST = Pattern.compile("[A-Za-z0-9][A-Za-z0-9.-]{0,252}");
    private static final Pattern BASE_URI = Pattern.compile("(?m)^\\s+baseUri:\\s*(\\S+)\\s*$");

    /** Writes the profile for this computer. */
    static PegasusServerConfig write(Path folder, String host, ClassLoader library) {
        if (!HOST.matcher(host).matches()) {
            throw unavailable(ConfigKeys.PEGASUS_HOST + " must be the name or the IP address of a computer", null);
        }
        try (InputStream original = library.getResourceAsStream(PROFILE)) {
            if (original == null) {
                throw unavailable("PegasusRAG has no profile local-ollama", null);
            }
            String profile = new String(original.readAllBytes(), StandardCharsets.UTF_8).replace("localhost", host);
            Matcher ollama = BASE_URI.matcher(profile);
            if (!ollama.find()) {
                throw unavailable("The profile local-ollama of PegasusRAG has no address of Ollama", null);
            }
            Path root = folder.toAbsolutePath().normalize();
            Path file = root.resolve(PROFILE);
            Files.createDirectories(file.getParent());
            Files.writeString(file, profile);
            return new PegasusServerConfig(root, URI.create(ollama.group(1)));
        } catch (IOException e) {
            throw unavailable("The folder " + ConfigKeys.PEGASUS_DIR + " cannot be written", e);
        }
    }

    private static EngineUnavailableException unavailable(String message, Throwable cause) {
        return new EngineUnavailableException(PegasusRagPort.ENGINE, message, cause);
    }
}
