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

import com.merlab.stackflow.storage.entity.ApiKeys;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.List;

/** {@link ApiKeyDao} with JPA (rule R4). */
@ApplicationScoped
@Transactional
public class ApiKeyDaoBean implements ApiKeyDao {

    @PersistenceContext
    EntityManager em;

    @Override
    public ApiKeys findById(Long id) {
        return em.find(ApiKeys.class, id);
    }

    @Override
    public List<ApiKeys> findByUser(Long userId) {
        return em.createNamedQuery("ApiKeys.findByUser", ApiKeys.class).setParameter("userId", userId).getResultList();
    }

    @Override
    public ApiKeys findByKeyHash(String keyHash) {
        return em.createNamedQuery("ApiKeys.findByKeyHash", ApiKeys.class)
                .setParameter("keyHash", keyHash)
                .getResultStream()
                .findFirst()
                .orElse(null);
    }

    @Override
    public void save(ApiKeys key) {
        em.persist(key);
        // createdAt comes from the database (DEFAULT CURRENT_TIMESTAMP): read it back
        em.flush();
        em.refresh(key);
    }

    @Override
    public void update(ApiKeys key) {
        em.merge(key);
    }

    @Override
    public void delete(ApiKeys key) {
        em.remove(em.contains(key) ? key : em.merge(key));
    }

    @Override
    public void deleteByUser(Long userId) {
        em.createNamedQuery("ApiKeys.deleteByUser").setParameter("userId", userId).executeUpdate();
    }
}
