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

import com.merlab.stackflow.storage.entity.MerlynixPrograms;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.List;

/** {@link MerlynixProgramDao} with JPA. */
@ApplicationScoped
@Transactional
public class MerlynixProgramDaoBean implements MerlynixProgramDao {

    @PersistenceContext
    EntityManager em;

    @Override
    public MerlynixPrograms findById(long id) {
        return em.find(MerlynixPrograms.class, id);
    }

    @Override
    public MerlynixPrograms findByName(String name) {
        return em.createNamedQuery("MerlynixPrograms.findByName", MerlynixPrograms.class).setParameter("name", name)
                .getResultList().stream().findFirst().orElse(null);
    }

    @Override
    public List<MerlynixPrograms> find(int offset, int limit) {
        return em.createNamedQuery("MerlynixPrograms.findAll", MerlynixPrograms.class).setFirstResult(offset)
                .setMaxResults(limit).getResultList();
    }

    @Override
    public long count() {
        return em.createNamedQuery("MerlynixPrograms.count", Long.class).getSingleResult();
    }

    @Override
    public void save(MerlynixPrograms program) {
        em.persist(program);
        em.flush();
    }

    @Override
    public void update(MerlynixPrograms program) {
        if (!em.contains(program)) {
            em.merge(program);
        }
        em.flush();
    }

    @Override
    public void delete(MerlynixPrograms program) {
        em.remove(em.contains(program) ? program : em.merge(program));
        em.flush();
    }
}
