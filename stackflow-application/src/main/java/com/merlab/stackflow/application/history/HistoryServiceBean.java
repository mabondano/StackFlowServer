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
package com.merlab.stackflow.application.history;

import com.merlab.stackflow.domain.history.EntityChangedEvent;
import com.merlab.stackflow.storage.dao.HistoryDao;
import com.merlab.stackflow.storage.dao.HistoryFilter;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.History;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.List;

/**
 * Writes every {@link EntityChangedEvent} to the table {@code history} (C5.3), in the transaction of the change, and
 * reads it again (C5.4).
 */
@ApplicationScoped
@Transactional
public class HistoryServiceBean implements HistoryService {

    private final HistoryDao history;
    private final UserDao users;

    @Inject
    public HistoryServiceBean(HistoryDao history, UserDao users) {
        this.history = history;
        this.users = users;
    }

    void onChange(@Observes EntityChangedEvent event) {
        history.save(new History(users.findByUsername(event.username()), event.username(), event.entityType(),
                event.entityId(), event.action(), event.description()));
    }

    @Override
    public List<History> find(HistoryFilter filter, int offset, int limit) {
        return history.find(filter, offset, limit);
    }

    @Override
    public long count(HistoryFilter filter) {
        return history.count(filter);
    }
}
