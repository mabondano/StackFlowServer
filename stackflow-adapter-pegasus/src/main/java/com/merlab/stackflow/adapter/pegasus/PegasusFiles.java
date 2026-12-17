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

import com.merlab.stackflow.domain.rag.RagDocument;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The files PegasusRAG writes (J11.2). It writes all of them below {@code target} in the folder where the server runs, and
 * an answer names them with their whole path.
 */
final class PegasusFiles {

    private static final long LARGEST = 100L << 20;

    private final Path root;
    private final Pattern path;

    /** @param root folder of its files */
    PegasusFiles(Path root) {
        this.root = root.toAbsolutePath().normalize();
        this.path = Pattern.compile(Pattern.quote(this.root + File.separator) + "[^\\r\\n]+");
    }

    /** The files this text names. They are read at once, because the next run may write them again. */
    List<RagDocument> named(String text) {
        Map<Path, RagDocument> files = new LinkedHashMap<>();
        Matcher names = path.matcher(text);
        while (names.find()) {
            try {
                Path file = Path.of(names.group().strip()).normalize();
                if (!files.containsKey(file) && file.startsWith(root) && Files.isRegularFile(file)
                        && Files.size(file) > 0 && Files.size(file) <= LARGEST) {
                    files.put(file, read(file));
                }
            } catch (InvalidPathException | IOException e) {
                // Only text that looks like a file, or it is gone: the answer is still the answer
            }
        }
        return List.copyOf(files.values());
    }

    static RagDocument read(Path file) throws IOException {
        byte[] bytes = Files.readAllBytes(file);
        return new RagDocument(file.getFileName().toString(), bytes.length, () -> new ByteArrayInputStream(bytes));
    }

    /** A text for clients: folders of this server are not their business. */
    String hide(String text, Path other) {
        String clean = text;
        Matcher names = path.matcher(text);
        while (names.find()) {
            String name = names.group();
            clean = clean.replace(name, name.substring(name.lastIndexOf(File.separatorChar) + 1));
        }
        return other == null ? clean : clean.replace(other + File.separator, "");
    }

    /** Puts a file where the library can read it. */
    static Path write(Path folder, RagDocument document) {
        try {
            Files.createDirectories(folder);
            Path file = folder.resolve(document.name().replaceAll("[^A-Za-z0-9._-]", "_"));
            try (var content = document.content().get()) {
                Files.copy(content, file);
            }
            return file;
        } catch (IOException e) {
            throw new UncheckedIOException("The file could not be copied for PegasusRAG", e);
        }
    }

    static void delete(Path folder, Path file) {
        try {
            Files.deleteIfExists(file);
            Files.deleteIfExists(folder);
        } catch (IOException e) {
            file.toFile().deleteOnExit();
        }
    }
}
