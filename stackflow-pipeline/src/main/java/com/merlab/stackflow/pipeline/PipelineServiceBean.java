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
package com.merlab.stackflow.pipeline;

import com.merlab.stackflow.application.ml.MLCoreService;
import com.merlab.stackflow.application.project.ProjectAccessPolicy;
import com.merlab.stackflow.application.project.ProjectService;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ForbiddenException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.history.EntityChangedEvent;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.storage.dao.PipelineDao;
import com.merlab.stackflow.storage.dao.ProjectDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.data.DataManagerService;
import com.merlab.stackflow.storage.data.DataManagerServiceBean;
import com.merlab.stackflow.storage.entity.PipelineVersions;
import com.merlab.stackflow.storage.entity.Pipelines;
import com.merlab.stackflow.storage.entity.Projects;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * {@link PipelineService}. {@link ProjectService} decides who sees the project, {@link PipelineValidator} which program is
 * correct.
 */
@ApplicationScoped
@Transactional
public class PipelineServiceBean implements PipelineService {

    private final ProjectService projects;
    private final ProjectDao projectDao;
    private final PipelineDao pipelines;
    private final UserDao users;
    private final DataManagerService data;
    private final PipelineValidator validator;
    private final MerlynixSteps merlynix;
    private final Event<EntityChangedEvent> changes;

    @Inject
    public PipelineServiceBean(ProjectService projects, ProjectDao projectDao, PipelineDao pipelines, UserDao users,
            DataManagerService data, MerLabCorePort merLabCore, MLCoreService mlCore, MerlynixSteps merlynix,
            Event<EntityChangedEvent> changes) {
        this.projects = projects;
        this.projectDao = projectDao;
        this.pipelines = pipelines;
        this.users = users;
        this.data = data;
        this.validator = new PipelineValidator(merLabCore::listRpnOperations, mlCore, merlynix);
        this.changes = changes;
        this.merlynix = merlynix;
    }

    @Override
    public SavedPipeline get(String username, boolean admin, long projectId) {
        projects.get(username, admin, projectId);
        return current(projectId);
    }

    private SavedPipeline current(long projectId) {
        Pipelines pipeline = pipelines.findByProject(projectId);
        if (pipeline == null) {
            return new SavedPipeline(projectId, null, false, new PipelineDefinition(List.of()), null, null);
        }
        return saved(projectId, pipeline, pipelines.findVersion(pipeline.getId(), pipeline.getCurrentVersion()));
    }

    @Override
    public SavedPipeline save(String username, boolean admin, long projectId, PipelineDefinition given) {
        pipelines.lock(projectId); // before anything is read
        Projects project = projects.get(username, admin, projectId);
        Users user = manager(username, admin, project);
        PipelineDefinition program = merlynix.fill(given);
        validator.check(program);
        checkLoads(program, project.getOwner().getUsername());

        Pipelines pipeline = pipelines.findByProject(projectId);
        if (pipeline == null) {
            pipeline = new Pipelines(project, 1);
            pipelines.save(pipeline);
        }
        PipelineVersions version = new PipelineVersions(pipeline, pipelines.lastVersion(pipeline.getId()) + 1, user);
        for (PipelineStep step : program.steps()) {
            version.addStep(step.kind().name(), step.operation(),
                    step.params().isEmpty() ? null : DataManagerServiceBean.write(step.params()));
        }
        pipelines.save(version);
        pipeline.setCurrentVersion(version.getVersionNumber());
        pipelines.update(pipeline);
        changed(username, projectId, "pipeline version " + version.getVersionNumber() + " saved");
        return saved(projectId, pipeline, version);
    }

    @Override
    public List<SavedPipeline> versions(String username, boolean admin, long projectId, int offset, int limit) {
        projects.get(username, admin, projectId);
        Pipelines pipeline = pipelines.findByProject(projectId);
        return pipeline == null ? List.of() : pipelines.findVersions(pipeline.getId(), offset, limit).stream()
                .map(version -> saved(projectId, pipeline, version)).toList();
    }

    @Override
    public long countVersions(String username, boolean admin, long projectId) {
        projects.get(username, admin, projectId);
        Pipelines pipeline = pipelines.findByProject(projectId);
        return pipeline == null ? 0 : pipelines.countVersions(pipeline.getId());
    }

    @Override
    public SavedPipeline use(String username, boolean admin, long projectId, int number) {
        pipelines.lock(projectId); // before anything is read
        manager(username, admin, projects.get(username, admin, projectId));
        Pipelines pipeline = pipelines.findByProject(projectId);
        PipelineVersions version = pipeline == null ? null : pipelines.findVersion(pipeline.getId(), number);
        if (version == null) {
            throw noVersion(projectId, number);
        }
        if (pipeline.getCurrentVersion() != number) {
            pipeline.setCurrentVersion(number);
            pipelines.update(pipeline);
            changed(username, projectId, "pipeline version " + number + " in use");
        }
        return saved(projectId, pipeline, version);
    }

    @Override
    public ProgramToRun toRun(String username, boolean admin, long projectId, Integer number) {
        ProgramToRun toRun = find(projects.get(username, admin, projectId), number);
        if (toRun == null) {
            throw noVersion(projectId, number);
        }
        return toRun;
    }

    @Override
    public ProgramToRun toTry(String username, boolean admin, long projectId, PipelineDefinition given) {
        Projects project = projects.get(username, admin, projectId);
        PipelineDefinition program = merlynix.fill(given);
        validator.check(program);
        return new ProgramToRun(new SavedPipeline(projectId, null, false, program, null, null),
                project.getOwner().getUsername(), loads(current(projectId).program()));
    }

    @Override
    public ProgramToRun find(long projectId, Integer number) {
        return find(projectDao.findById(projectId), number);
    }

    private ProgramToRun find(Projects project, Integer number) {
        SavedPipeline current = current(project.getId());
        SavedPipeline program = current;
        if (number != null && !number.equals(current.version())) {
            Pipelines pipeline = pipelines.findByProject(project.getId());
            PipelineVersions version = pipeline == null ? null : pipelines.findVersion(pipeline.getId(), number);
            if (version == null) {
                return null;
            }
            program = saved(project.getId(), pipeline, version);
        }
        return new ProgramToRun(program, project.getOwner().getUsername(), loads(current.program()));
    }

    /** The data that a program loads. */
    static Set<String> loads(PipelineDefinition program) {
        return program.steps().stream().filter(step -> step.kind() == StepKind.LOAD).map(PipelineStep::operation)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static ValidationFailedException noVersion(long projectId, int number) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail("version",
                "the pipeline of project " + projectId + " has no version " + number)));
    }

    /** The user, if it may change the pipeline. */
    private Users manager(String username, boolean admin, Projects project) {
        Users user = users.findByUsername(username);
        if (!ProjectAccessPolicy.mayManage(admin, user.getId(), project.getOwner().getId())) {
            throw new ForbiddenException("Only the owner or an ADMIN may change the pipeline of project "
                    + project.getId());
        }
        return user;
    }

    /** A {@code LOAD} lends its data to the members (P4), so only the data of the owner of the project is allowed. */
    private void checkLoads(PipelineDefinition program, String owner) {
        List<ErrorDetail> problems = new ArrayList<>();
        for (int i = 0; i < program.steps().size(); i++) {
            PipelineStep step = program.steps().get(i);
            if (step.kind() == StepKind.LOAD && !belongsTo(step.operation(), owner)) {
                problems.add(new ErrorDetail("steps[" + i + "].operation",
                        "the owner of the project has no " + step.operation()));
            }
        }
        if (!problems.isEmpty()) {
            throw new ValidationFailedException("Request is invalid", problems);
        }
    }

    private boolean belongsTo(String ref, String owner) {
        try {
            return owner.equals(data.owner(ref));
        } catch (NotFoundException | ValidationFailedException e) { // no such data, or a number that is too large
            return false;
        }
    }

    private void changed(String by, long projectId, String description) {
        changes.fire(new EntityChangedEvent(by, EntityChangedEvent.PROJECT, projectId, EntityChangedEvent.UPDATE,
                description));
    }

    private static SavedPipeline saved(long projectId, Pipelines pipeline, PipelineVersions version) {
        return new SavedPipeline(projectId, version.getVersionNumber(),
                version.getVersionNumber() == pipeline.getCurrentVersion(),
                new PipelineDefinition(version.getSteps().stream().map(step -> new PipelineStep(
                        StepKind.valueOf(step.getKind()), step.getOperation(),
                        DataManagerServiceBean.object(step.getParamsJson()))).toList()),
                version.getCreatedBy() == null ? null : version.getCreatedBy().getId(), version.getCreatedAt());
    }
}
