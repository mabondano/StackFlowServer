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

import com.merlab.stackflow.storage.entity.ScenarioRuns;
import com.merlab.stackflow.storage.entity.Scenarios;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.List;

/** {@link ScenarioDao} with JPA (rule R4). */
@ApplicationScoped
@Transactional
public class ScenarioDaoBean implements ScenarioDao {

    private static final String USER = "user";
    private static final String PROJECT = "project";
    private static final String SCENARIO = "scenario";

    @PersistenceContext
    EntityManager em;

    @Override
    public Scenarios findById(long id) {
        return em.find(Scenarios.class, id);
    }

    @Override
    public void lock(long id) {
        em.createNativeQuery("SELECT id FROM scenarios WHERE id = ?1 FOR UPDATE").setParameter(1, id).getResultList();
    }

    @Override
    public List<Scenarios> find(Long userId, int offset, int limit) {
        TypedQuery<Scenarios> query = userId == null ? em.createNamedQuery("Scenarios.findAll", Scenarios.class)
                : em.createNamedQuery("Scenarios.findVisible", Scenarios.class).setParameter(USER, userId);
        return query.setFirstResult(offset).setMaxResults(limit).getResultList();
    }

    @Override
    public long count(Long userId) {
        TypedQuery<Long> query = userId == null ? em.createNamedQuery("Scenarios.count", Long.class)
                : em.createNamedQuery("Scenarios.countVisible", Long.class).setParameter(USER, userId);
        return query.getSingleResult();
    }

    @Override
    public List<Long> findWithReference(Long userId, int limit) {
        TypedQuery<Long> query = userId == null ? em.createNamedQuery("Scenarios.idsWithReference", Long.class)
                : em.createNamedQuery("Scenarios.idsWithReferenceVisible", Long.class).setParameter(USER, userId);
        return query.setMaxResults(limit).getResultList();
    }

    @Override
    public void save(Scenarios scenario) {
        em.persist(scenario);
        em.flush();
        em.refresh(scenario); // the dates come from the database
    }

    @Override
    public void update(Scenarios scenario) {
        if (!em.contains(scenario)) {
            em.merge(scenario);
        }
        em.flush();
    }

    @Override
    public void delete(Scenarios scenario) {
        em.remove(em.contains(scenario) ? scenario : em.merge(scenario));
    }

    @Override
    public boolean isKept(long projectId, String entityType, long entityId, String owner) {
        TypedQuery<Long> query = owner == null ? em.createNamedQuery("ScenarioEntities.keptByNobody", Long.class)
                : em.createNamedQuery("ScenarioEntities.keptBy", Long.class).setParameter("owner", owner);
        return query.setParameter("type", entityType).setParameter("id", entityId).setParameter(PROJECT, projectId)
                .getSingleResult() > 0;
    }

    @Override
    public void leaveProject(long projectId) {
        em.createNamedQuery("Scenarios.leaveProject").setParameter(PROJECT, projectId).executeUpdate();
    }

    @Override
    public void deleteWithoutProject(long userId) {
        em.createNamedQuery("Scenarios.deleteWithoutProject").setParameter(USER, userId).executeUpdate();
    }

    @Override
    public ScenarioRuns findRun(long id) {
        return em.find(ScenarioRuns.class, id);
    }

    @Override
    public List<ScenarioRuns> findRuns(long scenarioId, int offset, int limit) {
        return em.createNamedQuery("ScenarioRuns.findByScenario", ScenarioRuns.class).setParameter(SCENARIO, scenarioId)
                .setFirstResult(offset).setMaxResults(limit).getResultList();
    }

    @Override
    public long countRuns(long scenarioId) {
        return em.createNamedQuery("ScenarioRuns.countByScenario", Long.class).setParameter(SCENARIO, scenarioId)
                .getSingleResult();
    }

    @Override
    public void lockRun(long id) {
        em.createNativeQuery("SELECT id FROM scenario_runs WHERE id = ?1 FOR UPDATE").setParameter(1, id).getResultList();
    }

    @Override
    public void closeRuns(String jobId, Instant now) {
        Query query = em.createNativeQuery("""
                UPDATE scenario_runs r JOIN job_queue j ON j.id = r.job_id
                SET r.status = IF(j.status = 'CANCELLED', 'CANCELLED', 'FAILED'),
                    r.error_code = IF(j.status = 'CANCELLED', NULL, COALESCE(j.error_code, 'INTERNAL_ERROR')),
                    r.error_message = IF(j.status = 'CANCELLED', NULL,
                                         COALESCE(j.error_message, 'The job ended before the run')),
                    r.finished_at = ?1
                WHERE r.status = 'RUNNING' AND j.status IN ('COMPLETED', 'FAILED', 'CANCELLED')"""
                + (jobId == null ? "" : " AND r.job_id = ?2")).setParameter(1, now);
        if (jobId != null) {
            query.setParameter(2, jobId);
        }
        query.executeUpdate();
    }

    @Override
    public void save(ScenarioRuns run) {
        em.persist(run);
    }

    @Override
    public void update(ScenarioRuns run) {
        em.merge(run);
    }
}
