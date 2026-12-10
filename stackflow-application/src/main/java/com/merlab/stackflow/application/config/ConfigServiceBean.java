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
package com.merlab.stackflow.application.config;

import com.merlab.stackflow.storage.dao.ConfigDao;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.eclipse.microprofile.config.Config;

/**
 * {@link ConfigService} (C5.1) with MicroProfile Config and the table {@code config}. The table is loaded at start by
 * the host; if something asks earlier, it is loaded then.
 */
@ApplicationScoped
public class ConfigServiceBean implements ConfigService {

    private final Config environment;
    private final ConfigDao dao;
    private volatile Map<String, String> table;

    @Inject
    public ConfigServiceBean(Config environment, ConfigDao dao) {
        this.environment = environment;
        this.dao = dao;
    }

    @Override
    public Optional<String> find(String key) {
        return environment.getOptionalValue(key, String.class).filter(value -> !value.isBlank())
                .or(() -> Optional.ofNullable(table().get(key)))
                .or(() -> ConfigKeys.defaultValue(key));
    }

    @Override
    public String get(String key) {
        return find(key).orElseThrow(() -> new IllegalStateException("Missing configuration: " + key));
    }

    @Override
    public void reload() {
        Map<String, String> loaded = new HashMap<>();
        dao.findAll().forEach(entry -> {
            if (entry.getValue() != null && !entry.getValue().isBlank()) {
                loaded.put(entry.getKey(), entry.getValue());
            }
        });
        table = Map.copyOf(loaded);
    }

    private Map<String, String> table() {
        if (table == null) {
            reload();
        }
        return table;
    }
}
