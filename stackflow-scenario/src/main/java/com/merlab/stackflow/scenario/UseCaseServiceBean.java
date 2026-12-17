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
package com.merlab.stackflow.scenario;

import com.merlab.stackflow.application.ml.MLCoreService;
import com.merlab.stackflow.application.project.ProjectService;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.pipeline.MerlynixSteps;
import com.merlab.stackflow.pipeline.PipelineExecutor;
import com.merlab.stackflow.pipeline.PipelineService;
import com.merlab.stackflow.pipeline.PipelineValidator;
import com.merlab.stackflow.pipeline.ProgramToRun;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.scenario.UseCaseContent.Operation;
import com.merlab.stackflow.scenario.UseCaseContent.Reference;
import com.merlab.stackflow.scenario.UseCaseStep.Kind;
import com.merlab.stackflow.storage.dao.ArchiveDao.Owner;
import com.merlab.stackflow.storage.dao.UseCaseDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.data.DataManagerServiceBean;
import com.merlab.stackflow.storage.entity.UseCases;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** {@link UseCaseService}. {@link UseCaseCheck} decides which steps are correct and what they need. */
@ApplicationScoped
@Transactional
public class UseCaseServiceBean implements UseCaseService {

    private static final String NAME = "name";
    private static final String PARAMS = "params";
    private static final String PROJECT = "PROJECT";
    private static final String SCENARIO = "SCENARIO";

    private final UseCaseDao useCases;
    private final UserDao users;
    private final ProjectService projects;
    private final ScenarioManager scenarios;
    private final ScenarioRunService scenarioRuns;
    private final PipelineService pipelines;
    private final UseCaseCheck check;
    private final MerlynixSteps merlynix;
    private final ArchiveKeeper archives;

    @Inject
    public UseCaseServiceBean(UseCaseDao useCases, UserDao users, ProjectService projects, ScenarioManager scenarios,
            ScenarioRunService scenarioRuns, PipelineService pipelines, PipelineExecutor executor,
            MerLabCorePort merLabCore, MLCoreService mlCore, MerlynixSteps merlynix, ArchiveKeeper archives) {
        this.useCases = useCases;
        this.users = users;
        this.projects = projects;
        this.scenarios = scenarios;
        this.scenarioRuns = scenarioRuns;
        this.pipelines = pipelines;
        this.check = new UseCaseCheck(new PipelineValidator(merLabCore::listRpnOperations, mlCore, merlynix),
                executor);
        this.archives = archives;
        this.merlynix = merlynix;
    }

    @Override
    public List<SavedUseCase> list(String username, boolean admin) {
        List<UseCases> found = admin ? useCases.findAll() : useCases.findByUser(user(username).getId());
        return found.stream().map(useCase -> saved(username, admin, useCase)).toList();
    }

    @Override
    public SavedUseCase get(String username, boolean admin, long id) {
        return saved(username, admin, find(username, admin, id));
    }

    @Override
    public boolean isVisible(String username, boolean admin, long id) {
        return maySee(user(username), admin, useCases.findById(id));
    }

    @Override
    public SavedUseCase create(String username, boolean admin, UseCaseContent content) {
        UseCases useCase = new UseCases(user(username));
        fill(useCase, username, admin, content);
        useCases.save(useCase);
        return saved(username, admin, useCase);
    }

    @Override
    public SavedUseCase update(String username, boolean admin, long id, UseCaseContent content,
            String why) {
        useCases.lock(id); // before anything is read
        UseCases useCase = find(username, admin, id);
        String before = ArchiveContent.write(content(useCase));
        fill(useCase, username, admin, content);
        archives.keep(Owner.useCase(id), before, ArchiveContent.write(content(useCase)), why, user(username));
        useCase.setUpdatedAt(Instant.now().truncatedTo(ChronoUnit.SECONDS));
        useCases.update(useCase);
        return saved(username, admin, useCase);
    }

    @Override
    public void delete(String username, boolean admin, long id) {
        useCases.lock(id); // before anything is read
        useCases.delete(find(username, admin, id));
    }

    /** A saved Merlynix program is copied, as in a pipeline (N2.3). */
    private UseCaseContent withPrograms(UseCaseContent content) {
        return new UseCaseContent(content.name(), content.description(), content.references(), content.operations(),
                content.config(), content.steps().stream().map(step -> {
                    Map<String, Object> params = step.kind() == UseCaseStep.Kind.MERLYNIX
                            ? merlynix.fill(step.operation(), step.params()) : null;
                    return params == null ? step : new UseCaseStep(step.name(), step.kind(), step.id(),
                            step.pipelineVersion(), step.input(), step.operation(), params);
                }).toList(), content.output());
    }

    private void fill(UseCases useCase, String username, boolean admin, UseCaseContent given) {
        UseCaseContent content = withPrograms(given);
        check.validate(content);
        Set<String> old = references(useCase).stream().map(UseCaseServiceBean::key).collect(Collectors.toSet());
        steps(useCase).stream().filter(step -> step.id() != null).map(step -> key(object(step))).forEach(old::add);
        for (int i = 0; i < content.references().size(); i++) {
            checkObject(content.references().get(i), "references[" + i + "].", old, username, admin);
        }
        List<UseCaseStep> steps = new ArrayList<>();
        for (UseCaseStep step : content.steps()) {
            String at = UseCaseCheck.at(steps.size());
            if (step.id() != null) {
                checkObject(object(step), at, old, username, admin);
            }
            steps.add(step.kind() == Kind.PROJECT ? withVersion(step, at, username, admin) : step);
        }
        useCase.change(content.name(), content.description(), json(content.operations()));
        useCase.changeSteps(content.config().isEmpty() ? null : DataManagerServiceBean.write(content.config()),
                steps.isEmpty() ? null : DataManagerServiceBean.write(steps.stream().map(UseCaseStep::toMap).toList()),
                content.output());
        useCase.getReferences().clear();
        content.references().forEach(one -> useCase.addReference(one.type(), one.id(), one.role()));
    }

    /** @param old keys of what was already there; it may stay, also if it is gone */
    private void checkObject(Reference object, String at, Set<String> old, String username, boolean admin) {
        if (!old.contains(key(object)) && !isAvailable(username, admin, object)) {
            throw invalid(at + "id", "there is no " + object.type() + " " + object.id() + " that you can use");
        }
    }

    /** Without a version, the one in use now; none if the pipeline has no version yet, or the project is gone. */
    private UseCaseStep withVersion(UseCaseStep step, String at, String username, boolean admin) {
        if (!isAvailable(username, admin, object(step))) {
            return step;
        }
        ProgramToRun toRun = pipelines.find(step.id(), step.pipelineVersion());
        if (toRun == null) {
            throw invalid(at + "pipelineVersion", "the pipeline of project " + step.id() + " has no version "
                    + step.pipelineVersion());
        }
        return step.withVersion(toRun.pipeline().version());
    }

    private static ValidationFailedException invalid(String field, String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail(field, message)));
    }

    /** What a step {@code SCENARIO} or {@code PROJECT} runs. */
    private static Reference object(UseCaseStep step) {
        return new Reference(step.kind().name(), step.id(), null);
    }

    private static List<UseCaseStep> steps(UseCases useCase) {
        return DataManagerServiceBean.list(useCase.getStepsJson()).stream().map(UseCaseStep::of).toList();
    }

    private List<String> missing(String username, boolean admin, UseCaseContent content) {
        if (content.steps().isEmpty()) {
            return List.of("steps");
        }
        Set<String> missing = new LinkedHashSet<>();
        for (int i = 0; i < content.steps().size(); i++) {
            missing.addAll(missing(username, admin, i, content.steps().get(i), content.config()));
        }
        return List.copyOf(missing);
    }

    private Set<String> missing(String username, boolean admin, int index, UseCaseStep step, Map<String, Object> config) {
        if (step.id() == null) {
            return check.missing(index, step, config, username, admin);
        }
        Set<String> gone = Set.of(UseCaseCheck.at(index) + "id");
        if (!isAvailable(username, admin, object(step))) {
            return gone;
        }
        if (step.kind() == Kind.SCENARIO) {
            ScenarioReadiness readiness = scenarioRuns.check(username, admin, step.id(), Revision.FIXED);
            if (readiness.state() == ScenarioReadiness.State.FORBIDDEN) { // the user has left its project
                return gone;
            }
            return readiness.missing().stream().map(one -> UseCaseCheck.at(index) + "scenario." + one.field())
                    .collect(Collectors.toCollection(LinkedHashSet::new));
        }
        ProgramToRun toRun = pipelines.find(step.id(), step.pipelineVersion());
        return toRun == null ? gone : check.missing(index, step, config, username, admin, toRun);
    }

    private static String key(Reference reference) {
        return reference.type() + ":" + reference.id();
    }

    private boolean isAvailable(String username, boolean admin, Reference reference) {
        return switch (reference.type()) {
            case PROJECT -> projects.isVisible(username, admin, reference.id());
            case SCENARIO -> scenarios.isVisible(username, admin, reference.id());
            default -> false;
        };
    }

    private UseCases find(String username, boolean admin, long id) {
        UseCases useCase = useCases.findById(id);
        if (!maySee(user(username), admin, useCase)) {
            throw new NotFoundException("Use case not found: " + id);
        }
        return useCase;
    }

    private static boolean maySee(Users user, boolean admin, UseCases useCase) {
        return useCase != null && (admin || user.getId().equals(useCase.getUser().getId()));
    }

    private Users user(String username) {
        Users user = username == null ? null : users.findByUsername(username);
        if (user == null) {
            throw new UnauthorizedException("Missing, invalid or expired token"); // deleted after the login
        }
        return user;
    }

    private static UseCaseContent content(UseCases useCase) {
        return new UseCaseContent(useCase.getName(), useCase.getDescription(), references(useCase),
                operations(useCase.getOperationsJson()), DataManagerServiceBean.object(useCase.getConfigJson()),
                steps(useCase), useCase.getOutputStep());
    }

    private SavedUseCase saved(String username, boolean admin, UseCases useCase) {
        UseCaseContent content = content(useCase);
        return new SavedUseCase(useCase.getId(), content,
                content.references().stream().map(one -> isAvailable(username, admin, one)).toList(),
                missing(username, admin, content), useCase.getUser().getId(), useCase.getCreatedAt(),
                useCase.getUpdatedAt());
    }

    private static List<Reference> references(UseCases useCase) {
        return useCase.getReferences().stream()
                .map(one -> new Reference(one.getObjectType(), one.getObjectId(), one.getRole())).toList();
    }

    private static String json(List<Operation> operations) {
        return operations.isEmpty() ? null : DataManagerServiceBean.write(operations.stream().map(operation -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put(NAME, operation.name());
            if (operation.params() != null) {
                map.put(PARAMS, operation.params());
            }
            return map;
        }).toList());
    }

    @SuppressWarnings("unchecked") // written by json()
    private static List<Operation> operations(String json) {
        return DataManagerServiceBean.list(json).stream()
                .map(one -> new Operation((String) one.get(NAME), (Map<String, Object>) one.get(PARAMS))).toList();
    }
}
