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

import com.merlab.stackflow.storage.entity.StoredFiles;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.List;

@ApplicationScoped
@Transactional
public class StoredFileDaoBean implements StoredFileDao {

    @PersistenceContext
    EntityManager em;

    @Override
    public StoredFiles findById(Long id) {
        return em.find(StoredFiles.class, id);
    }

    @Override
    public List<StoredFiles> findAll() {
        return em.createNamedQuery("StoredFiles.findAll", StoredFiles.class).getResultList();
    }

    @Override
    public List<StoredFiles> findByOwner(Long userId) {
        return em.createNamedQuery("StoredFiles.findByOwner", StoredFiles.class).setParameter("userId", userId)
                .getResultList();
    }

    @Override
    public long countBySha256(String sha256) {
        return em.createNamedQuery("StoredFiles.findBySha256", StoredFiles.class).setParameter("sha256", sha256)
                .getResultList().size();
    }

    @Override
    public void save(StoredFiles file) {
        em.persist(file);
        // createdAt comes from the database (DEFAULT CURRENT_TIMESTAMP): read it back
        em.flush();
        em.refresh(file);
    }

    @Override
    public void delete(StoredFiles file) {
        em.remove(em.contains(file) ? file : em.merge(file));
    }

    @Override
    public void keepWithoutOwner(Long userId) {
        em.createNamedQuery("StoredFiles.keepWithoutOwner").setParameter("userId", userId).executeUpdate();
    }
}
