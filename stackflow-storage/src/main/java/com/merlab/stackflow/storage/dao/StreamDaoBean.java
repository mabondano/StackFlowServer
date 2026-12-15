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

import com.merlab.stackflow.storage.entity.StreamResults;
import com.merlab.stackflow.storage.entity.Streams;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.List;

/** {@link StreamDao} with JPA. */
@ApplicationScoped
@Transactional
public class StreamDaoBean implements StreamDao {

    private static final String USER = "user";
    private static final String STREAM = "stream";

    @PersistenceContext
    EntityManager em;

    @Override
    public Streams findById(long id) {
        return em.find(Streams.class, id);
    }

    @Override
    public void lock(long id) {
        em.createNativeQuery("SELECT id FROM streams WHERE id = ?1 FOR UPDATE").setParameter(1, id).getResultList();
    }

    @Override
    public void lockOfProject(long projectId) {
        em.createNativeQuery("SELECT id FROM streams WHERE project_id = ?1 FOR UPDATE").setParameter(1, projectId)
                .getResultList();
    }

    @Override
    public void lockOfCreator(long userId) {
        em.createNativeQuery("SELECT id FROM streams WHERE creator_id = ?1 FOR UPDATE").setParameter(1, userId)
                .getResultList();
    }

    @Override
    public List<Streams> find(Long userId, int offset, int limit) {
        TypedQuery<Streams> query = userId == null ? em.createNamedQuery("Streams.findAll", Streams.class)
                : em.createNamedQuery("Streams.findVisible", Streams.class).setParameter(USER, userId);
        return query.setFirstResult(offset).setMaxResults(limit).getResultList();
    }

    @Override
    public long count(Long userId) {
        return userId == null ? em.createNamedQuery("Streams.count", Long.class).getSingleResult()
                : em.createNamedQuery("Streams.countVisible", Long.class).setParameter(USER, userId).getSingleResult();
    }

    @Override
    public List<Streams> findByState(String state) {
        return em.createNamedQuery("Streams.findByState", Streams.class).setParameter("state", state).getResultList();
    }

    @Override
    public void save(Streams stream) {
        em.persist(stream);
        em.flush();
        em.refresh(stream); // the date comes from the database
    }

    @Override
    public void update(Streams stream) {
        if (!em.contains(stream)) {
            em.merge(stream);
        }
        em.flush();
    }

    @Override
    public void delete(Streams stream) {
        em.remove(em.contains(stream) ? stream : em.merge(stream));
    }

    @Override
    public void setState(long id, String state, String error) {
        em.createNamedQuery("Streams.setState").setParameter("state", state).setParameter("error", error)
                .setParameter("id", id).executeUpdate();
        Streams stream = em.find(Streams.class, id);
        if (stream != null) {
            em.refresh(stream);
        }
    }

    @Override
    public boolean saveResult(StreamResults result, long nextPosition, long dropped) {
        int found = em.createNamedQuery("Streams.moveOn").setParameter("window", result.getWindowIndex() + 1)
                .setParameter("position", nextPosition).setParameter("dropped", dropped)
                .setParameter("id", result.getStreamId()).executeUpdate();
        if (found > 0) {
            em.persist(result);
        }
        return found > 0;
    }

    @Override
    public void addDropped(long id, long dropped) {
        em.createNativeQuery("UPDATE streams SET dropped_points = dropped_points + ?1 WHERE id = ?2")
                .setParameter(1, dropped).setParameter(2, id).executeUpdate();
    }

    @Override
    public List<StreamResults> findResults(long streamId, int offset, int limit) {
        return em.createNamedQuery("StreamResults.findByStream", StreamResults.class).setParameter(STREAM, streamId)
                .setFirstResult(offset).setMaxResults(limit).getResultList();
    }

    @Override
    public List<StreamResults> findResultsAfter(long streamId, long windowIndex, int limit) {
        return em.createNamedQuery("StreamResults.findAfter", StreamResults.class).setParameter(STREAM, streamId)
                .setParameter("after", windowIndex).setMaxResults(limit).getResultList();
    }

    @Override
    public long countResults(long streamId) {
        return em.createNamedQuery("StreamResults.countByStream", Long.class).setParameter(STREAM, streamId)
                .getSingleResult();
    }

    @Override
    public int deleteOldResults(Instant now) {
        return em.createNativeQuery("DELETE r FROM stream_results r JOIN streams s ON s.id = r.stream_id "
                + "WHERE r.produced_at < DATE_SUB(?1, INTERVAL s.retention_days DAY)").setParameter(1, now).executeUpdate();
    }
}
