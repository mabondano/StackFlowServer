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

import com.merlab.stackflow.storage.entity.DatasetData;
import com.merlab.stackflow.storage.entity.Datasets;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.ArrayList;
import java.util.List;

@ApplicationScoped
@Transactional
public class DatasetDaoBean implements DatasetDao {

    @PersistenceContext
    EntityManager em;

    /** Whole rows in one block: about 65536 values, like a row of {@code signal_data}, and at least one row. */
    static int rowsPerBlock(int columns) {
        return Math.max(1, SignalDaoBean.PART / Math.max(1, columns));
    }

    @Override
    public Datasets findById(Long id) {
        return em.find(Datasets.class, id);
    }

    @Override
    public List<Datasets> findAll() {
        return em.createNamedQuery("Datasets.findAll", Datasets.class).getResultList();
    }

    @Override
    public List<Datasets> findByUser(Long userId) {
        return em.createNamedQuery("Datasets.findByUser", Datasets.class).setParameter("userId", userId)
                .getResultList();
    }

    @Override
    public void save(Datasets dataset, List<List<Double>> rows) {
        em.persist(dataset);
        int block = rowsPerBlock(rows.isEmpty() ? 1 : rows.get(0).size());
        for (int from = 0; from < rows.size(); from += block) {
            List<Double> values = new ArrayList<>();
            rows.subList(from, Math.min(from + block, rows.size())).forEach(values::addAll);
            em.persist(new DatasetData(dataset, SignalBytes.FORMAT, SignalBytes.write(values)));
        }
        // createdAt comes from the database (DEFAULT CURRENT_TIMESTAMP): read it back
        em.flush();
        em.refresh(dataset);
    }

    @Override
    public void update(Datasets dataset) {
        em.merge(dataset);
    }

    @Override
    public void delete(Datasets dataset) {
        em.createNamedQuery("DatasetData.deleteByDataset").setParameter("datasetId", dataset.getId()).executeUpdate();
        em.remove(em.contains(dataset) ? dataset : em.merge(dataset));
    }

    @Override
    public List<List<Double>> rows(Long datasetId, int columns, long offset, int limit) {
        int block = rowsPerBlock(columns);
        List<Long> ids = em.createNamedQuery("DatasetData.ids", Long.class).setParameter("datasetId", datasetId)
                .getResultList();
        List<List<Double>> page = new ArrayList<>(Math.max(0, limit));
        for (int part = (int) (offset / block); part < ids.size() && page.size() < limit; part++) {
            DatasetData row = em.find(DatasetData.class, ids.get(part));
            List<Double> values = SignalBytes.read(row.getData());
            em.detach(row); // the bytes need not stay in memory
            int count = values.size() / Math.max(1, columns);
            for (int r = part == offset / block ? (int) (offset % block) : 0; r < count && page.size() < limit; r++) {
                page.add(List.copyOf(values.subList(r * columns, (r + 1) * columns)));
            }
        }
        return page;
    }

    @Override
    public void keepWithoutOwner(Long userId) {
        em.createNamedQuery("Datasets.keepWithoutOwner").setParameter("userId", userId).executeUpdate();
    }
}
