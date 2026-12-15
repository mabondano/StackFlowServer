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

import com.merlab.stackflow.storage.entity.Workspaces;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.List;

/** {@link WorkspaceDao} with JPA (rule R4). */
@ApplicationScoped
@Transactional
public class WorkspaceDaoBean implements WorkspaceDao {

    @PersistenceContext
    EntityManager em;

    @Override
    public Workspaces findById(long id) {
        return em.find(Workspaces.class, id);
    }

    @Override
    public List<Workspaces> findAll() {
        return em.createNamedQuery("Workspaces.findAll", Workspaces.class).getResultList();
    }

    @Override
    public List<Workspaces> findByUser(long userId) {
        return em.createNamedQuery("Workspaces.findByUser", Workspaces.class).setParameter("user", userId)
                .getResultList();
    }

    @Override
    public void save(Workspaces workspace) {
        em.persist(workspace);
        em.flush();
        em.refresh(workspace); // the dates come from the database
    }

    @Override
    public void update(Workspaces workspace) {
        em.merge(workspace);
    }

    @Override
    public void delete(Workspaces workspace) {
        em.remove(em.contains(workspace) ? workspace : em.merge(workspace));
    }
}
