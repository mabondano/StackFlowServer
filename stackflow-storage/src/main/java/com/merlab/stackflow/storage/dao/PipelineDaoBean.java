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

import com.merlab.stackflow.storage.entity.PipelineVersions;
import com.merlab.stackflow.storage.entity.Pipelines;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;
import java.util.List;

/** {@link PipelineDao} with JPA (rule R4). */
@ApplicationScoped
@Transactional
public class PipelineDaoBean implements PipelineDao {

    private static final String PIPELINE = "pipeline";

    @PersistenceContext
    EntityManager em;

    @Override
    public Pipelines findByProject(long projectId) {
        return byProject(projectId).getResultStream().findFirst().orElse(null);
    }

    private TypedQuery<Pipelines> byProject(long projectId) {
        return em.createNamedQuery("Pipelines.findByProject", Pipelines.class).setParameter("project", projectId);
    }

    /** The row of the project is the lock, because the first version has no row of its own to lock. */
    @Override
    public Pipelines lockByProject(long projectId) {
        em.createNativeQuery("SELECT id FROM projects WHERE id = ?1 FOR UPDATE").setParameter(1, projectId)
                .getResultList();
        return byProject(projectId).setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultStream().findFirst()
                .orElse(null);
    }

    /** With {@code FOR UPDATE}: it reads what is stored now, not what was there when the transaction began. */
    @Override
    public int lastVersion(long pipelineId) {
        return ((Number) em.createNativeQuery("SELECT COALESCE(MAX(version_number), 0) FROM pipeline_versions "
                + "WHERE pipeline_id = ?1 FOR UPDATE").setParameter(1, pipelineId).getSingleResult()).intValue();
    }

    @Override
    public PipelineVersions findVersion(long pipelineId, int number) {
        return em.createNamedQuery("PipelineVersions.findByNumber", PipelineVersions.class)
                .setParameter(PIPELINE, pipelineId).setParameter("number", number)
                .getResultStream().findFirst().orElse(null);
    }

    @Override
    public List<PipelineVersions> findVersions(long pipelineId, int offset, int limit) {
        List<Long> ids = em.createNamedQuery("PipelineVersions.findIds", Long.class).setParameter(PIPELINE, pipelineId)
                .setFirstResult(offset).setMaxResults(limit).getResultList();
        return ids.isEmpty() ? List.of()
                : em.createNamedQuery("PipelineVersions.findByIds", PipelineVersions.class).setParameter("ids", ids)
                        .getResultList();
    }

    @Override
    public long countVersions(long pipelineId) {
        return em.createNamedQuery("PipelineVersions.count", Long.class).setParameter(PIPELINE, pipelineId)
                .getSingleResult();
    }

    @Override
    public void save(Pipelines pipeline) {
        em.persist(pipeline);
    }

    @Override
    public void save(PipelineVersions version) {
        em.persist(version);
        // createdAt comes from the database (DEFAULT CURRENT_TIMESTAMP): read it back
        em.flush();
        em.refresh(version);
    }

    @Override
    public void update(Pipelines pipeline) {
        em.merge(pipeline);
    }
}
