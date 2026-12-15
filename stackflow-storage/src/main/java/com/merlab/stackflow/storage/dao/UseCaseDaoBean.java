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

import com.merlab.stackflow.storage.entity.UseCases;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.List;

/** {@link UseCaseDao} with JPA (rule R4). */
@ApplicationScoped
@Transactional
public class UseCaseDaoBean implements UseCaseDao {

    @PersistenceContext
    EntityManager em;

    @Override
    public UseCases findById(long id) {
        return em.find(UseCases.class, id);
    }

    @Override
    public void lock(long id) {
        em.createNativeQuery("SELECT id FROM use_cases WHERE id = ?1 FOR UPDATE").setParameter(1, id).getResultList();
    }

    @Override
    public List<UseCases> findAll() {
        return em.createNamedQuery("UseCases.findAll", UseCases.class).getResultList();
    }

    @Override
    public List<UseCases> findByUser(long userId) {
        return em.createNamedQuery("UseCases.findByUser", UseCases.class).setParameter("user", userId).getResultList();
    }

    @Override
    public void save(UseCases useCase) {
        em.persist(useCase);
        em.flush();
        em.refresh(useCase); // the dates come from the database
    }

    @Override
    public void update(UseCases useCase) {
        if (!em.contains(useCase)) {
            em.merge(useCase);
        }
        em.flush();
    }

    @Override
    public void delete(UseCases useCase) {
        em.remove(em.contains(useCase) ? useCase : em.merge(useCase));
    }
}
