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

import com.merlab.stackflow.storage.entity.Archives;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;
import java.util.List;

/** {@link ArchiveDao} with JPA. */
@ApplicationScoped
@Transactional
public class ArchiveDaoBean implements ArchiveDao {

    @PersistenceContext
    EntityManager em;

    @Override
    public Archives findById(long id) {
        return em.find(Archives.class, id);
    }

    @Override
    public List<Archives> find(Owner owner, int offset, int limit) {
        return query("Archives.find", Archives.class, owner).setFirstResult(offset).setMaxResults(limit).getResultList();
    }

    @Override
    public long count(Owner owner) {
        return query("Archives.count", Long.class, owner).getSingleResult();
    }

    @Override
    public int lastVersion(Owner owner) {
        Integer last = query("Archives.last", Integer.class, owner).getSingleResult();
        return last == null ? 0 : last;
    }

    @Override
    public void save(Archives archive) {
        em.persist(archive);
        em.flush();
    }

    @Override
    public void prune(Owner owner, int version) {
        of(em.createNamedQuery("Archives.prune"), owner).setParameter("version", version).executeUpdate();
    }

    private <T> TypedQuery<T> query(String name, Class<T> type, Owner owner) {
        TypedQuery<T> query = em.createNamedQuery(name, type);
        of(query, owner);
        return query;
    }

    private static Query of(Query query, Owner owner) {
        return query.setParameter("scenario", owner.scenarioId()).setParameter("useCase", owner.useCaseId());
    }
}
