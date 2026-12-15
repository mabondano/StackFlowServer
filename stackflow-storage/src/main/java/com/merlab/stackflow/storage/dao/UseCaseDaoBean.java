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

import com.merlab.stackflow.storage.entity.UseCaseRuns;
import com.merlab.stackflow.storage.entity.UseCases;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.List;

/** {@link UseCaseDao} with JPA (rule R4). */
@ApplicationScoped
@Transactional
public class UseCaseDaoBean implements UseCaseDao {

    private static final String USE_CASE = "useCase";

    /** The runs that a job has left behind, and how their last state depends on the job. */
    private static final String LEFT_BEHIND =
            " WHERE r.status = 'RUNNING' AND j.status IN ('COMPLETED', 'FAILED', 'CANCELLED')";
    private static final String STATE = """
            %1$s.status = IF(j.status = 'CANCELLED', 'CANCELLED', 'FAILED'),
            %1$s.error_code = IF(j.status = 'CANCELLED', NULL, COALESCE(j.error_code, 'INTERNAL_ERROR')),
            %1$s.error_message = IF(j.status = 'CANCELLED', NULL,
                                    COALESCE(j.error_message, 'The job ended before the run')),
            %1$s.finished_at = :now""";

    @PersistenceContext
    EntityManager em;

    @Override
    public UseCases findById(long id) {
        return em.find(UseCases.class, id);
    }

    @Override
    public void lock(long id) {
        em.createNativeQuery("SELECT id FROM use_cases WHERE id = ?1 FOR UPDATE").setParameter(1, id).getResultList();
    }

    @Override
    public List<UseCases> findAll() {
        return em.createNamedQuery("UseCases.findAll", UseCases.class).getResultList();
    }

    @Override
    public List<UseCases> findByUser(long userId) {
        return em.createNamedQuery("UseCases.findByUser", UseCases.class).setParameter("user", userId).getResultList();
    }

    @Override
    public void save(UseCases useCase) {
        em.persist(useCase);
        em.flush();
        em.refresh(useCase); // the dates come from the database
    }

    @Override
    public void update(UseCases useCase) {
        if (!em.contains(useCase)) {
            em.merge(useCase);
        }
        em.flush();
    }

    @Override
    public void delete(UseCases useCase) {
        em.remove(em.contains(useCase) ? useCase : em.merge(useCase));
    }

    @Override
    public UseCaseRuns findRun(long id) {
        return em.find(UseCaseRuns.class, id);
    }

    @Override
    public List<UseCaseRuns> findRuns(long useCaseId, int offset, int limit) {
        return em.createNamedQuery("UseCaseRuns.findByUseCase", UseCaseRuns.class).setParameter(USE_CASE, useCaseId)
                .setFirstResult(offset).setMaxResults(limit).getResultList();
    }

    @Override
    public long countRuns(long useCaseId) {
        return em.createNamedQuery("UseCaseRuns.countByUseCase", Long.class).setParameter(USE_CASE, useCaseId)
                .getSingleResult();
    }

    @Override
    public void lockRun(long id) {
        em.createNativeQuery("SELECT id FROM use_case_runs WHERE id = ?1 FOR UPDATE").setParameter(1, id).getResultList();
    }

    @Override
    public void closeRuns(String jobId, Instant now) {
        String runs = " JOIN job_queue j ON j.id = r.job_id ";
        String steps = "UPDATE use_case_run_steps s JOIN use_case_runs r ON r.id = s.run_id" + runs + "SET ";
        close(steps + "s.status = 'SKIPPED'", " AND s.status = 'PENDING'", jobId, null);
        close(steps + STATE.formatted("s"), " AND s.status = 'RUNNING'", jobId, now);
        close("UPDATE use_case_runs r" + runs + "SET " + STATE.formatted("r"), "", jobId, now);
    }

    /** @param now only if {@code update} uses it */
    private void close(String update, String which, String jobId, Instant now) {
        Query query = em.createNativeQuery(update + LEFT_BEHIND + which + (jobId == null ? "" : " AND r.job_id = :job"));
        if (now != null) {
            query.setParameter("now", now);
        }
        if (jobId != null) {
            query.setParameter("job", jobId);
        }
        query.executeUpdate();
    }

    @Override
    public void save(UseCaseRuns run) {
        em.persist(run);
        em.flush();
    }

    @Override
    public void update(UseCaseRuns run) {
        if (!em.contains(run)) {
            em.merge(run);
        }
        em.flush();
    }
}
