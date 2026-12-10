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
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.Schedule;
import com.merlab.stackflow.storage.entity.Schedules;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** {@link ScheduleDao} with JPA (rule R4). */
@ApplicationScoped
@Transactional
public class ScheduleDaoBean implements ScheduleDao {

    private static final String SELECT = "SELECT s FROM Schedules s LEFT JOIN FETCH s.user u";

    @PersistenceContext
    EntityManager em;

    private final UserDao users;

    @Inject
    public ScheduleDaoBean(UserDao users) {
        this.users = users;
    }

    @Override
    public long save(Schedule schedule) {
        Users owner = users.findByUsername(schedule.createdBy());
        if (owner == null) {
            throw new NotFoundException("User not found: " + schedule.createdBy());
        }
        Schedules entity = new Schedules(owner, schedule.createdAt());
        JobEntityMapper.copy(schedule, entity);
        em.persist(entity);
        return entity.getId();
    }

    @Override
    public Optional<Schedule> find(long id) {
        return em.createQuery(SELECT + " WHERE s.id = :id", Schedules.class).setParameter("id", id)
                .getResultStream().findFirst().map(JobEntityMapper::toDomain);
    }

    @Override
    public List<Schedule> list(String username) {
        return em.createQuery(SELECT + " WHERE :name IS NULL OR u.username = :name ORDER BY s.description, s.id",
                Schedules.class).setParameter("name", username)
                .getResultList().stream().map(JobEntityMapper::toDomain).toList();
    }

    @Override
    public List<Schedule> findEnabled() {
        return em.createQuery(SELECT + " WHERE s.status = :status ORDER BY s.id", Schedules.class)
                .setParameter("status", JobEntityMapper.ACTIVE)
                .getResultList().stream().map(JobEntityMapper::toDomain).toList();
    }

    @Override
    public boolean update(Schedule schedule) {
        return em.createQuery("UPDATE Schedules s SET s.description = :name, s.cronExpression = :cron, "
                + "s.jobType = :type, s.payloadJson = :payload, s.status = :status, s.nextRunAt = :next WHERE s.id = :id")
                .setParameter("name", schedule.name())
                .setParameter("cron", schedule.cron())
                .setParameter("type", schedule.jobType().name())
                .setParameter("payload", JobEntityMapper.write(schedule.payload()))
                .setParameter("status", JobEntityMapper.status(schedule))
                .setParameter("next", schedule.nextFireAt())
                .setParameter("id", schedule.id())
                .executeUpdate() > 0;
    }

    @Override
    public boolean fired(long id, JobId job, Instant firedAt, Instant nextFireAt) {
        em.flush(); // the job may have been saved in this transaction, and job_id points to it
        return em.createQuery("UPDATE Schedules s SET s.jobId = :job, s.lastRunAt = :fired, s.nextRunAt = :next "
                + "WHERE s.id = :id")
                .setParameter("job", job.toString())
                .setParameter("fired", firedAt)
                .setParameter("next", nextFireAt)
                .setParameter("id", id)
                .executeUpdate() > 0;
    }

    @Override
    public void setNextFireAt(long id, Instant nextFireAt) {
        em.createQuery("UPDATE Schedules s SET s.nextRunAt = :next WHERE s.id = :id")
                .setParameter("next", nextFireAt)
                .setParameter("id", id)
                .executeUpdate();
    }

    @Override
    public boolean delete(long id) {
        return em.createQuery("DELETE FROM Schedules s WHERE s.id = :id").setParameter("id", id).executeUpdate() > 0;
    }
}
