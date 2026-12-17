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

import com.merlab.stackflow.storage.entity.Plugins;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.List;

/** {@link PluginDao} with JPA (rule R4). */
@ApplicationScoped
@Transactional
public class PluginDaoBean implements PluginDao {

    @PersistenceContext
    EntityManager em;

    @Override
    public List<Plugins> findAll() {
        return em.createNamedQuery("Plugins.findAll", Plugins.class).getResultList();
    }

    @Override
    public Plugins findById(long id) {
        return em.find(Plugins.class, id);
    }

    @Override
    public Plugins findByName(String name) {
        return em.createNamedQuery("Plugins.findByName", Plugins.class).setParameter("name", name).getResultStream()
                .findFirst().orElse(null);
    }

    @Override
    public void save(Plugins plugin) {
        em.persist(plugin);
        // registeredAt comes from the database: read it back
        em.flush();
        em.refresh(plugin);
    }

    @Override
    public void update(Plugins plugin) {
        em.merge(plugin);
    }

    @Override
    public void delete(Plugins plugin) {
        em.remove(em.contains(plugin) ? plugin : em.merge(plugin));
    }
}
