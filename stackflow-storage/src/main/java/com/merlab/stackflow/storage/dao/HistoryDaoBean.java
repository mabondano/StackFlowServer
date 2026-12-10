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
package com.merlab.stackflow.storage.dao;

import com.merlab.stackflow.storage.entity.History;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** {@link HistoryDao} with JPA (rule R4). */
@ApplicationScoped
@Transactional
public class HistoryDaoBean implements HistoryDao {

    @PersistenceContext
    EntityManager em;

    @Override
    public void save(History entry) {
        em.persist(entry);
    }

    @Override
    public List<History> find(HistoryFilter filter, int offset, int limit) {
        return query("SELECT h FROM History h", filter, " ORDER BY h.date DESC, h.id DESC", History.class)
                .setFirstResult(offset)
                .setMaxResults(limit)
                .getResultList();
    }

    @Override
    public long count(HistoryFilter filter) {
        return query("SELECT COUNT(h) FROM History h", filter, "", Long.class).getSingleResult();
    }

    /** Only the conditions that are used; the values are always parameters, never part of the text. */
    private <T> TypedQuery<T> query(String select, HistoryFilter filter, String order, Class<T> type) {
        Map<String, Object> values = new LinkedHashMap<>();
        List<String> conditions = new ArrayList<>();
        if (filter.entityType() != null) {
            conditions.add("h.entityType = :entityType");
            values.put("entityType", filter.entityType());
        }
        if (filter.username() != null) {
            conditions.add("h.username = :username");
            values.put("username", filter.username());
        }
        if (filter.from() != null) {
            conditions.add("h.date >= :from");
            values.put("from", filter.from());
        }
        if (filter.to() != null) {
            conditions.add("h.date < :to");
            values.put("to", filter.to());
        }
        String where = conditions.isEmpty() ? "" : " WHERE " + String.join(" AND ", conditions);
        TypedQuery<T> query = em.createQuery(select + where + order, type);
        values.forEach(query::setParameter);
        return query;
    }
}
