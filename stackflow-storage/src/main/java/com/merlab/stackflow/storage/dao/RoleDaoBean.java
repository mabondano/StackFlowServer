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

import com.merlab.stackflow.storage.entity.Roles;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.List;

/** {@link RoleDao} with JPA (rule R4). {@code @Transactional}: the CDI translation of the v1 {@code @Stateless}. */
@ApplicationScoped
@Transactional
public class RoleDaoBean implements RoleDao {

    @PersistenceContext
    EntityManager em;

    @Override
    public void create(Roles role) {
        em.persist(role);
    }

    @Override
    public void save(Roles role) {
        em.merge(role);
    }

    @Override
    public void update(Roles role) {
        em.merge(role);
    }

    @Override
    public void delete(Roles role) {
        em.remove(em.contains(role) ? role : em.merge(role));
    }

    @Override
    public Roles findById(Long id) {
        return em.find(Roles.class, id);
    }

    @Override
    public Roles findByName(String name) {
        return em.createNamedQuery("Roles.findByName", Roles.class)
                .setParameter("name", name)
                .getResultStream()
                .findFirst()
                .orElse(null);
    }

    @Override
    public List<Roles> findAll() {
        return em.createNamedQuery("Roles.findAll", Roles.class).getResultList();
    }
}
