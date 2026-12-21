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

import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobQuery;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.storage.entity.JobEvents;
import com.merlab.stackflow.storage.entity.JobQueue;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** {@link JobQueueDao} with JPA (rule R4). */
@ApplicationScoped
@Transactional
public class JobQueueDaoBean implements JobQueueDao {

    /** The owner comes with the job, so a list needs only one query. */
    private static final String SELECT = "SELECT j FROM JobQueue j LEFT JOIN FETCH j.createdBy u";

    @PersistenceContext
    EntityManager em;

    private final UserDao users;

    @Inject
    public JobQueueDaoBean(UserDao users) {
        this.users = users;
    }

    @Override
    public void save(Job job) {
        Users owner = job.createdBy() == null ? null : users.findByUsername(job.createdBy());
        em.persist(JobEntityMapper.toEntity(job, owner));
    }

    @Override
    public Optional<Job> find(JobId id) {
        return em.createQuery(SELECT + " WHERE j.id = :id", JobQueue.class)
                .setParameter("id", id.toString())
                .getResultStream().findFirst().map(JobEntityMapper::toDomain);
    }

    @Override
    public List<Job> list(JobQuery query) {
        return filtered(SELECT, query, " ORDER BY j.createdAt DESC, j.id", JobQueue.class)
                .setFirstResult(query.offset())
                .setMaxResults(query.limit())
                .getResultList().stream().map(JobEntityMapper::toDomain).toList();
    }

    @Override
    public long count(JobQuery query) {
        return filtered("SELECT COUNT(j) FROM JobQueue j LEFT JOIN j.createdBy u", query, "", Long.class)
                .getSingleResult();
    }

    @Override
    public List<Job> findByStatus(JobStatus status) {
        return em.createQuery(SELECT + " WHERE j.status = :status ORDER BY j.createdAt, j.id", JobQueue.class)
                .setParameter("status", status.name())
                .getResultList().stream().map(JobEntityMapper::toDomain).toList();
    }

    @Override
    public boolean updateStatus(JobId id, JobStatus target, Instant now) {
        JobQueue entity = locked(id);
        Job job = JobEntityMapper.toDomain(entity);
        if (!job.status().canTransitionTo(target)) {
            return false;
        }
        Job changed = job.transitionTo(target, now);
        entity.setStatus(changed.status().name());
        entity.setStartedAt(changed.startedAt());
        entity.setFinishedAt(changed.finishedAt());
        em.flush();
        return true;
    }

    /**
     * The {@code UPDATE} locks the row until the end of the transaction, so the next thread waits and then gets the next
     * number. It does not touch {@code version}: progress never collides with a change of the state.
     */
    @Override
    public long appendEvent(JobId id, JobEvent event) {
        int found = em.createNativeQuery("UPDATE job_queue SET event_seq = event_seq + 1 WHERE id = :id")
                .setParameter("id", id.toString())
                .executeUpdate();
        if (found == 0) {
            throw notFound(id);
        }
        long sequence = ((Number) em.createNativeQuery("SELECT event_seq FROM job_queue WHERE id = :id")
                .setParameter("id", id.toString())
                .getSingleResult()).longValue();
        em.persist(JobEntityMapper.toEntity(em.getReference(JobQueue.class, id.toString()), sequence, event));
        return sequence;
    }

    @Override
    public List<JobEvent> events(JobId id, long after) {
        return em.createQuery("SELECT e FROM JobEvents e WHERE e.job.id = :id AND e.seq > :after ORDER BY e.seq",
                JobEvents.class)
                .setParameter("id", id.toString())
                .setParameter("after", after)
                .getResultList().stream().map(JobEntityMapper::toDomain).toList();
    }

    @Override
    public void saveResult(JobId id, JobResult result) {
        String json = JobEntityMapper.write(result.value());
        JobQueue entity = locked(id);
        entity.setResultJson(json);
        entity.setErrorCode(JobEntityMapper.cut(result.errorCode(), 64));
        entity.setErrorMessage(JobEntityMapper.cut(result.errorMessage(), 1024));
        em.flush();
    }

    @Override
    public Optional<JobResult> result(JobId id) {
        JobQueue entity = em.find(JobQueue.class, id.toString());
        if (entity == null) {
            return Optional.empty();
        }
        return switch (JobStatus.valueOf(entity.getStatus())) {
            case COMPLETED -> Optional.of(JobResult.success(JobEntityMapper.read(entity.getResultJson())));
            case FAILED -> Optional.of(JobResult.failure(
                    entity.getErrorCode() == null ? "INTERNAL_ERROR" : entity.getErrorCode(),
                    entity.getErrorMessage()));
            default -> Optional.empty();
        };
    }

    /** The job, locked until the end of the transaction. */
    private JobQueue locked(JobId id) {
        JobQueue entity = em.find(JobQueue.class, id.toString(), LockModeType.PESSIMISTIC_WRITE);
        if (entity == null) {
            throw notFound(id);
        }
        return entity;
    }

    /** Only the conditions that are used; the values are always parameters, never part of the text. */
    private <T> TypedQuery<T> filtered(String select, JobQuery query, String order, Class<T> type) {
        Map<String, Object> values = new LinkedHashMap<>();
        List<String> conditions = new ArrayList<>();
        if (query.type() != null) {
            conditions.add("j.type = :type");
            values.put("type", query.type().name());
        }
        if (query.status() != null) {
            conditions.add("j.status = :status");
            values.put("status", query.status().name());
        }
        if (query.createdBy() != null) {
            conditions.add("u.username = :createdBy");
            values.put("createdBy", query.createdBy());
        }
        if (query.correlationId() != null) {
            conditions.add("j.correlationId = :correlationId");
            values.put("correlationId", query.correlationId());
        }
        String where = conditions.isEmpty() ? "" : " WHERE " + String.join(" AND ", conditions);
        TypedQuery<T> typed = em.createQuery(select + where + order, type);
        values.forEach(typed::setParameter);
        return typed;
    }

    @Override
    public void keepWithoutOwner(Long userId) {
        em.createNativeQuery("UPDATE job_queue SET created_by = NULL WHERE created_by = :user").setParameter("user", userId)
                .executeUpdate();
    }

    private static NotFoundException notFound(JobId id) {
        return new NotFoundException("Job not found: " + id);
    }
}
