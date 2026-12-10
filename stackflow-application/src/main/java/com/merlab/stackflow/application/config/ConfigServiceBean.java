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

import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.storage.dao.ConfigDao;
import com.merlab.stackflow.storage.entity.Config;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * {@link ConfigService} (C5.1) with MicroProfile Config and the table {@code config}. The table is loaded at start by
 * the host; if something asks earlier, it is loaded then.
 */
@ApplicationScoped
public class ConfigServiceBean implements ConfigService {

    /** Size of the column {@code value} (TEXT) in bytes. */
    static final int MAX_VALUE_BYTES = 65_535;

    private static final String DEFAULT_TYPE = "STRING";

    private final org.eclipse.microprofile.config.Config environment;
    private final ConfigDao dao;
    private final ConfigChanges changes;
    private volatile Map<String, String> table;

    @Inject
    public ConfigServiceBean(org.eclipse.microprofile.config.Config environment, ConfigDao dao,
            ConfigChanges changes) {
        this.environment = environment;
        this.dao = dao;
        this.changes = changes;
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

    @Override
    public List<Config> list() {
        return dao.findAll();
    }

    /** No transaction around all steps: the table is loaded again only after the change is stored for good. */
    @Override
    public Config save(String by, String key, String value, String type) {
        if (ConfigKeys.isSecret(key)) {
            throw invalid("key", "secrets are not stored here, but in config/stackflow.local.properties");
        }
        if (value != null && value.getBytes(StandardCharsets.UTF_8).length > MAX_VALUE_BYTES) {
            throw invalid("value", "is longer than " + MAX_VALUE_BYTES + " bytes");
        }
        Config entry = dao.findByKey(key);
        if (entry == null) {
            entry = new Config();
        }
        entry.setKey(key);
        entry.setValue(value);
        entry.setType(type == null ? DEFAULT_TYPE : type);
        changes.save(by, entry);
        reload();
        return entry;
    }

    @Override
    public void delete(String by, String key) {
        Config entry = dao.findByKey(key);
        if (entry == null) {
            throw new NotFoundException("Configuration entry not found: " + key);
        }
        changes.delete(by, entry);
        reload();
    }

    private static ValidationFailedException invalid(String field, String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail(field, message)));
    }
}
