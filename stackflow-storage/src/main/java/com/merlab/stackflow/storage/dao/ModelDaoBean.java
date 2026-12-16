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

import com.merlab.stackflow.storage.entity.ModelFiles;
import com.merlab.stackflow.storage.entity.Models;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.List;

@ApplicationScoped
@Transactional
public class ModelDaoBean implements ModelDao {

    @PersistenceContext
    EntityManager em;

    @Override
    public Models findById(Long id) {
        return em.find(Models.class, id);
    }

    @Override
    public List<Models> findAll() {
        return em.createNamedQuery("Models.findAll", Models.class).getResultList();
    }

    @Override
    public List<Models> findByUser(Long userId) {
        return em.createNamedQuery("Models.findByUser", Models.class).setParameter("userId", userId).getResultList();
    }

    @Override
    public void save(Models model) {
        insert(model);
    }

    /** createdAt comes from the database (DEFAULT CURRENT_TIMESTAMP): it is read back. */
    private void insert(Object entity) {
        em.persist(entity);
        em.flush();
        em.refresh(entity);
    }

    @Override
    public void update(Models model) {
        em.merge(model);
    }

    @Override
    public void delete(Models model) {
        em.createNamedQuery("ModelFiles.deleteByModel").setParameter("modelId", model.getId()).executeUpdate();
        em.remove(em.contains(model) ? model : em.merge(model));
    }

    @Override
    public void keepWithoutOwner(Long userId) {
        em.createNamedQuery("Models.keepWithoutOwner").setParameter("userId", userId).executeUpdate();
    }

    @Override
    public List<ModelFiles> files(Long modelId) {
        return em.createNamedQuery("ModelFiles.findByModel", ModelFiles.class).setParameter("modelId", modelId)
                .getResultList();
    }

    @Override
    public void saveFile(ModelFiles file) {
        insert(file);
    }

    @Override
    public void lock(Models model) {
        em.refresh(model, LockModeType.PESSIMISTIC_WRITE);
    }

    @Override
    public boolean startTraining(Long id) {
        return em.createNamedQuery("Models.startTraining").setParameter("id", id).executeUpdate() == 1;
    }

    @Override
    public void failTrainings(Long id) {
        em.createNamedQuery("Models.failTrainings").setParameter("id", id).executeUpdate();
    }
}
