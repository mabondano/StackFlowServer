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

import com.merlab.stackflow.domain.history.EntityChangedEvent;
import com.merlab.stackflow.storage.dao.ConfigDao;
import com.merlab.stackflow.storage.entity.Config;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

/**
 * Stores a change of the table {@code config} together with its entry in the history, in one transaction (C5.3).
 * {@link ConfigServiceBean} loads the table again afterwards, when the change is stored for good.
 */
@ApplicationScoped
@Transactional
public class ConfigChanges {

    private final ConfigDao dao;
    private final Event<EntityChangedEvent> changes;

    @Inject
    public ConfigChanges(ConfigDao dao, Event<EntityChangedEvent> changes) {
        this.dao = dao;
        this.changes = changes;
    }

    public void save(String by, Config entry) {
        boolean created = entry.getId() == null;
        dao.save(entry);
        changed(by, entry, created ? EntityChangedEvent.CREATE : EntityChangedEvent.UPDATE, "saved");
    }

    public void delete(String by, Config entry) {
        dao.delete(entry);
        changed(by, entry, EntityChangedEvent.DELETE, "deleted");
    }

    private void changed(String by, Config entry, String action, String what) {
        changes.fire(new EntityChangedEvent(by, EntityChangedEvent.CONFIG, entry.getId(), action,
                "configuration " + entry.getKey() + " " + what));
    }
}
