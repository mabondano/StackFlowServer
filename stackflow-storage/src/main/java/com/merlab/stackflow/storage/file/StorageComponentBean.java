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
package com.merlab.stackflow.storage.file;

import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.config.ConfigProvider;
import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.domain.monitor.Component;
import com.merlab.stackflow.domain.monitor.Component.Kind;
import com.merlab.stackflow.domain.monitor.ComponentSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/** The folder with the bytes of {@code /files} (K2.1). */
@ApplicationScoped
public class StorageComponentBean implements ComponentSource {

    private static final String NAME = "storage";

    private final ConfigProvider config;

    @Inject
    public StorageComponentBean(ConfigProvider config) {
        this.config = config;
    }

    @Override
    public Component component() {
        Path folder = Path.of(config.get(ConfigKeys.STORAGE_DIR)).toAbsolutePath().normalize();
        try {
            Files.createDirectories(folder);
            long free = Files.getFileStore(folder).getUsableSpace();
            boolean works = Files.isWritable(folder) && free > 0;
            return new Component(NAME, Kind.STORAGE, works ? HealthState.UP : HealthState.DOWN, null,
                    works ? null : "No files can be stored: the folder is read-only or the disk is full",
                    Map.of("folder", folder.toString(), "freeBytes", String.valueOf(free)));
        } catch (IOException e) {
            return new Component(NAME, Kind.STORAGE, HealthState.DOWN, null, "The folder cannot be used",
                    Map.of("folder", folder.toString()));
        }
    }
}
