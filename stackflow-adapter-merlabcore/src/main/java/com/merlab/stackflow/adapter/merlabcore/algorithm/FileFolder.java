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
package com.merlab.stackflow.adapter.merlabcore.algorithm;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The only folder whose files the algorithms may read and write (DA-012): whoever uses the REST must not reach the other
 * files of the server. It always has the {@link #SAMPLES}, so the examples work at once.
 */
final class FileFolder {

    /** Tables that the server puts into the folder when they are asked for (E7.5) → their place in the libraries. */
    private static final Map<String, String> SAMPLES = Map.of(
            "samples/house_prices.csv", "data/house_prices_csv_Sample.csv",
            "samples/house_prices.json", "data/house_prices.json",
            "samples/house_prices.h5", "samples/house_prices.h5");

    private final Supplier<Path> folder;

    FileFolder(Supplier<Path> folder) {
        this.folder = folder;
    }

    /** @param name inside the folder, such as {@code signal.txt} or {@code models/a.txt} */
    Path resolve(String name, String at) {
        Path root = folder.get().toAbsolutePath().normalize();
        try {
            Path file = root.resolve(name).normalize();
            if (name.isBlank() || !file.startsWith(root) || file.equals(root)) {
                throw new InputProblem(at, "must be a file inside the folder of stackflow.ml.filesDir");
            }
            Files.createDirectories(file.getParent());
            if (!file.getParent().toRealPath().startsWith(root.toRealPath())
                    || Files.isSymbolicLink(file)) { // a link would lead out again
                throw new InputProblem(at, "must be a file inside the folder of stackflow.ml.filesDir");
            }
            putSample(root.relativize(file).toString().replace('\\', '/'), file);
            return file;
        } catch (InvalidPathException e) {
            throw new InputProblem(at, "is not the name of a file");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static synchronized void putSample(String name, Path file) throws IOException {
        if (SAMPLES.containsKey(name) && !Files.exists(file)) {
            try (InputStream sample = FileFolder.class.getClassLoader().getResourceAsStream(SAMPLES.get(name))) {
                Files.copy(sample, file);
            }
        }
    }

    /** A message of MerLabCore without the place of the folder on the server. */
    String hide(String message) {
        return message.replace(folder.get().toAbsolutePath().normalize() + File.separator, "");
    }
}
