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

import com.merlab.stackflow.storage.entity.DbConnections;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.List;

@ApplicationScoped
@Transactional
public class DbConnectionDaoBean implements DbConnectionDao {

    @PersistenceContext
    EntityManager em;

    @Override
    public DbConnections findById(Long id) {
        return em.find(DbConnections.class, id);
    }

    @Override
    public List<DbConnections> findAll() {
        return em.createNamedQuery("DbConnections.findAll", DbConnections.class).getResultList();
    }

    @Override
    public List<DbConnections> findByUser(Long userId) {
        return em.createNamedQuery("DbConnections.findByUser", DbConnections.class).setParameter("userId", userId)
                .getResultList();
    }

    @Override
    public void save(DbConnections connection) {
        em.persist(connection);
        // createdAt comes from the database (DEFAULT CURRENT_TIMESTAMP): read it back
        em.flush();
        em.refresh(connection);
    }

    @Override
    public void update(DbConnections connection) {
        em.merge(connection);
    }

    @Override
    public void delete(DbConnections connection) {
        em.remove(em.contains(connection) ? connection : em.merge(connection));
    }

    @Override
    public void deleteByUser(Long userId) {
        findByUser(userId).forEach(this::delete);
    }
}
