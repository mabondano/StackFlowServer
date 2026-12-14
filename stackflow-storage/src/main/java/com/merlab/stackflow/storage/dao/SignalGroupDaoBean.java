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

import com.merlab.stackflow.storage.entity.SignalGroups;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.List;

@ApplicationScoped
@Transactional
public class SignalGroupDaoBean implements SignalGroupDao {

    @PersistenceContext
    EntityManager em;

    @Override
    public SignalGroups findById(Long id) {
        return em.find(SignalGroups.class, id);
    }

    @Override
    public List<SignalGroups> findAll() {
        return em.createNamedQuery("SignalGroups.findAll", SignalGroups.class).getResultList();
    }

    @Override
    public List<SignalGroups> findByUser(Long userId) {
        return em.createNamedQuery("SignalGroups.findByUser", SignalGroups.class).setParameter("userId", userId)
                .getResultList();
    }

    @Override
    public void save(SignalGroups group) {
        em.persist(group);
        // createdAt comes from the database (DEFAULT CURRENT_TIMESTAMP): read it back
        em.flush();
        em.refresh(group);
    }

    @Override
    public void update(SignalGroups group) {
        em.merge(group);
    }

    @Override
    public void delete(SignalGroups group) {
        em.remove(em.contains(group) ? group : em.merge(group));
    }

    @Override
    public void deleteByUser(Long userId) {
        findByUser(userId).forEach(this::delete);
    }
}
