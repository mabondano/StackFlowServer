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

import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.domain.job.PostProcessTask;
import com.merlab.stackflow.domain.job.PostProcessTask.State;
import com.merlab.stackflow.storage.entity.JobQueue;
import com.merlab.stackflow.storage.entity.PostProcessTasks;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** {@link PostProcessTaskDao} with JPA (rule R4). */
@ApplicationScoped
@Transactional
public class PostProcessTaskDaoBean implements PostProcessTaskDao {

    private static final List<String> FINAL =
            Arrays.stream(JobStatus.values()).filter(JobStatus::isFinal).map(JobStatus::name).toList();

    @PersistenceContext
    EntityManager em;

    @Override
    public long save(JobId parent, JobType jobType, Map<String, Object> payload, JobStatus onStatus, Instant now) {
        // Not read: if the job ended between the read and the insert, MariaDB would refuse the insert (error 1020)
        JobQueue job = em.getReference(JobQueue.class, parent.toString());
        PostProcessTasks entity = new PostProcessTasks(job, jobType.name(), JobEntityMapper.write(payload),
                onStatus.name(), State.WAITING.name(), now);
        em.persist(entity);
        return entity.getId();
    }

    @Override
    public Optional<PostProcessTask> find(long id) {
        return Optional.ofNullable(em.find(PostProcessTasks.class, id)).map(JobEntityMapper::toDomain);
    }

    @Override
    public List<PostProcessTask> list(JobId parent) {
        return em.createQuery("SELECT t FROM PostProcessTasks t WHERE t.job.id = :id ORDER BY t.id",
                PostProcessTasks.class)
                .setParameter("id", parent.toString())
                .getResultList().stream().map(JobEntityMapper::toDomain).toList();
    }

    @Override
    public Optional<PostProcessTask> lockWaiting(long id) {
        return Optional.ofNullable(em.find(PostProcessTasks.class, id, LockModeType.PESSIMISTIC_WRITE))
                .map(JobEntityMapper::toDomain)
                .filter(task -> task.state() == State.WAITING);
    }

    @Override
    public void finish(long id, State state, JobId startedJobId) {
        PostProcessTasks entity = em.find(PostProcessTasks.class, id);
        entity.setStatus(state.name());
        entity.setStartedJobId(startedJobId == null ? null : startedJobId.toString());
    }

    @Override
    public List<PostProcessTask> leftBehind() {
        return em.createQuery("SELECT t FROM PostProcessTasks t WHERE t.status = :waiting AND t.job.status IN :ended "
                + "ORDER BY t.id", PostProcessTasks.class)
                .setParameter("waiting", State.WAITING.name())
                .setParameter("ended", FINAL)
                .getResultList().stream().map(JobEntityMapper::toDomain).toList();
    }
}
