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

import com.merlab.stackflow.storage.entity.AlertEvents;
import com.merlab.stackflow.storage.entity.AlertRules;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.List;

/** {@link AlertDao} with JPA. */
@ApplicationScoped
@Transactional
public class AlertDaoBean implements AlertDao {

    private static final String USER = "user";

    @PersistenceContext
    EntityManager em;

    @Override
    public AlertRules findRule(long id) {
        return em.find(AlertRules.class, id);
    }

    @Override
    public List<AlertRules> findRules(Long userId) {
        return userId == null ? em.createNamedQuery("AlertRules.findAll", AlertRules.class).getResultList()
                : em.createNamedQuery("AlertRules.findByUser", AlertRules.class).setParameter(USER, userId).getResultList();
    }

    @Override
    public List<AlertRules> findRulesOfStream(long streamId) {
        return em.createNamedQuery("AlertRules.findByStream", AlertRules.class).setParameter("stream", streamId)
                .getResultList();
    }

    @Override
    public List<AlertRules> findRulesOfServer() {
        return em.createNamedQuery("AlertRules.findOfServer", AlertRules.class).getResultList();
    }

    @Override
    public void saveRule(AlertRules rule) {
        em.persist(rule);
        em.flush();
        em.refresh(rule); // the date comes from the database
    }

    @Override
    public void updateRule(AlertRules rule) {
        if (!em.contains(rule)) {
            em.merge(rule);
        }
        em.flush();
    }

    @Override
    public void deleteRule(AlertRules rule) {
        em.remove(em.contains(rule) ? rule : em.merge(rule));
    }

    @Override
    public AlertEvents findAlert(long id) {
        return em.find(AlertEvents.class, id);
    }

    @Override
    public List<AlertEvents> findAlerts(Long userId, String state, Instant from, int offset, int limit) {
        return filter(em.createNamedQuery("AlertEvents.find", AlertEvents.class), userId, state, from)
                .setFirstResult(offset).setMaxResults(limit).getResultList();
    }

    @Override
    public long countAlerts(Long userId, String state, Instant from) {
        return filter(em.createNamedQuery("AlertEvents.count", Long.class), userId, state, from).getSingleResult();
    }

    private static <T> TypedQuery<T> filter(TypedQuery<T> query, Long userId, String state, Instant from) {
        return query.setParameter(USER, userId).setParameter("state", state).setParameter("since", from);
    }

    @Override
    public void setActions(long id, String scenarioJobId, String useCaseJobId, String error) {
        em.createNamedQuery("AlertEvents.setActions").setParameter("scenarioJob", scenarioJobId)
                .setParameter("useCaseJob", useCaseJobId).setParameter("error", error).setParameter("id", id)
                .executeUpdate();
    }

    @Override
    public List<AlertEvents> findAlertsAfter(Long userId, long id, int limit) {
        return em.createNamedQuery("AlertEvents.findAfter", AlertEvents.class).setParameter(USER, userId)
                .setParameter("after", id).setMaxResults(limit).getResultList();
    }

    @Override
    public long lastAlertId(Long userId) {
        Long last = em.createNamedQuery("AlertEvents.lastId", Long.class).setParameter(USER, userId).getSingleResult();
        return last == null ? 0 : last;
    }

    @Override
    public Instant lastAlert(long ruleId) {
        return em.createNamedQuery("AlertEvents.last", Instant.class).setParameter("rule", ruleId).getSingleResult();
    }

    @Override
    public void saveAlert(AlertEvents alert) {
        em.persist(alert);
        em.flush();
    }

    @Override
    public void updateAlert(AlertEvents alert) {
        if (!em.contains(alert)) {
            em.merge(alert);
        }
        em.flush();
    }
}
