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
package com.merlab.stackflow.host;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.storage.dao.PipelineDao;
import com.merlab.stackflow.storage.dao.ProjectDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.PipelineSteps;
import com.merlab.stackflow.storage.entity.PipelineVersions;
import com.merlab.stackflow.storage.entity.Pipelines;
import com.merlab.stackflow.storage.entity.Projects;
import com.merlab.stackflow.storage.entity.Users;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@code PipelineDaoBean} (GSM2.2) on stackflowdb_test; every test is rolled back. */
@QuarkusTest
class PipelineDaoTest {

    @Inject
    PipelineDao pipelines;

    @Inject
    ProjectDao projects;

    @Inject
    UserDao users;

    @Inject
    EntityManager em;

    private Users user(String name) {
        Users user = new Users(null, name, name + "@merlab.local", "x".repeat(60));
        users.save(user);
        return user;
    }

    private Projects project(Users owner) {
        Projects project = new Projects("Voice spectrum", null, owner);
        projects.save(project);
        return project;
    }

    private PipelineVersions version(Pipelines pipeline, Users by, String... operations) {
        PipelineVersions version = new PipelineVersions(pipeline, pipelines.lastVersion(pipeline.getId()) + 1, by);
        for (String operation : operations) {
            version.addStep("RPN", operation, null);
        }
        pipelines.save(version);
        return version;
    }

    private static List<String> operations(PipelineVersions version) {
        return version.getSteps().stream().map(PipelineSteps::getOperation).toList();
    }

    @Test
    @TestTransaction
    void versionsKeepTheirStepsInOrder() {
        Users owner = user("pipeline-owner");
        Projects project = project(owner);
        assertNull(pipelines.findByProject(project.getId()));
        assertNull(pipelines.lockByProject(project.getId()));

        Pipelines pipeline = new Pipelines(project, 1);
        pipelines.save(pipeline);
        PipelineVersions first = version(pipeline, owner);
        assertTrue(Duration.between(first.getCreatedAt(), Instant.now()).abs().toMinutes() < 2, "createdAt in UTC");
        PipelineVersions second = new PipelineVersions(pipeline, 2, owner);
        second.addStep("RPN", "norm", null);
        second.addStep("RPN", "cutoff lpf", null);
        second.addStep("ALGORITHM", "com.merlab.signals.ml.KMeansProcessor2", "{\"params\":{\"k\":\"$k\"}}");
        pipelines.save(second);
        version(pipeline, owner, "fft");
        pipeline.setCurrentVersion(3);
        pipelines.update(pipeline);
        em.flush();
        em.clear();

        Pipelines stored = pipelines.lockByProject(project.getId());
        assertEquals(3, stored.getCurrentVersion());
        assertEquals(3, pipelines.lastVersion(stored.getId()));
        assertEquals(3, pipelines.countVersions(stored.getId()));
        PipelineVersions found = pipelines.findVersion(stored.getId(), 2);
        assertEquals(List.of("norm", "cutoff lpf", "com.merlab.signals.ml.KMeansProcessor2"), operations(found));
        assertEquals("{\"params\":{\"k\":\"$k\"}}", found.getSteps().get(2).getParamsJson());
        assertEquals(owner.getId(), found.getCreatedBy().getId());
        assertEquals(List.of(), pipelines.findVersion(stored.getId(), 1).getSteps(), "a version may be empty");
        assertNull(pipelines.findVersion(stored.getId(), 4));
        assertEquals(List.of(3, 2), pipelines.findVersions(stored.getId(), 0, 2).stream()
                .map(PipelineVersions::getVersionNumber).toList());
        assertEquals(List.of(1), pipelines.findVersions(stored.getId(), 2, 2).stream()
                .map(PipelineVersions::getVersionNumber).toList());
        assertEquals(List.of(), pipelines.findVersions(stored.getId(), 9, 2));
    }

    @Test
    @TestTransaction
    void aProjectTakesItsPipelineWithIt() {
        Users owner = user("pipeline-owner");
        Projects project = project(owner);
        Pipelines pipeline = new Pipelines(project, 1);
        pipelines.save(pipeline);
        version(pipeline, owner, "fft");
        em.clear();

        projects.delete(projects.findById(project.getId()));
        em.flush();
        em.clear();
        assertNull(pipelines.findByProject(project.getId()));
        assertEquals(0, pipelines.countVersions(pipeline.getId()));
    }
}
