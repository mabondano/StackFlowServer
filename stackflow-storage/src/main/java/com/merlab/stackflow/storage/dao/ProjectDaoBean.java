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

import com.merlab.stackflow.storage.entity.Projects;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.List;

/** {@link ProjectDao} with JPA (rule R4). */
@ApplicationScoped
@Transactional
public class ProjectDaoBean implements ProjectDao {

    @PersistenceContext
    EntityManager em;

    @Override
    public Projects findById(Long id) {
        return em.find(Projects.class, id);
    }

    @Override
    public List<Projects> findAll() {
        return em.createNamedQuery("Projects.findAll", Projects.class).getResultList();
    }

    @Override
    public List<Projects> findByOwnerOrMember(Long userId) {
        return em.createNamedQuery("Projects.findByOwnerOrMember", Projects.class)
                .setParameter("userId", userId)
                .getResultList();
    }

    @Override
    public void save(Projects project) {
        em.persist(project);
        // createdAt comes from the database (DEFAULT CURRENT_TIMESTAMP): read it back
        em.flush();
        em.refresh(project);
    }

    @Override
    public void update(Projects project) {
        em.merge(project);
    }

    @Override
    public void delete(Projects project) {
        em.remove(em.contains(project) ? project : em.merge(project));
    }

    @Override
    public long countByOwner(Long userId) {
        return em.createNamedQuery("Projects.countByOwner", Long.class)
                .setParameter("userId", userId)
                .getSingleResult();
    }

    /** Native, because the table {@code signals} gets its entity only in group F. */
    @Override
    public boolean hasSignals(Long projectId) {
        return !em.createNativeQuery("SELECT id FROM signals WHERE project_id = ?1 LIMIT 1")
                .setParameter(1, projectId)
                .getResultList()
                .isEmpty();
    }

    /** Native, because the join table {@code project_users} has no entity. */
    @Override
    public void removeMember(Long userId) {
        em.createNativeQuery("DELETE FROM project_users WHERE user_id = ?1").setParameter(1, userId).executeUpdate();
    }
}
