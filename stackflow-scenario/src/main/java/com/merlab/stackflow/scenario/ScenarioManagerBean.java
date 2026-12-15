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

import com.merlab.stackflow.application.project.ProjectAccessPolicy;
import com.merlab.stackflow.application.project.ProjectService;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ForbiddenException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.pipeline.LentData;
import com.merlab.stackflow.pipeline.PipelineExecutor;
import com.merlab.stackflow.pipeline.PipelineRunRequest;
import com.merlab.stackflow.pipeline.PipelineService;
import com.merlab.stackflow.pipeline.ProgramToRun;
import com.merlab.stackflow.storage.dao.ArchiveDao.Owner;
import com.merlab.stackflow.storage.dao.ScenarioDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.data.DataManagerServiceBean;
import com.merlab.stackflow.storage.entity.Projects;
import com.merlab.stackflow.storage.entity.ScenarioEntities;
import com.merlab.stackflow.storage.entity.ScenarioRuns;
import com.merlab.stackflow.storage.entity.Scenarios;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * {@link ScenarioManager}. {@link ScenarioCheck} decides which data the scenario may use and whether it can run.
 */
@ApplicationScoped
@Transactional
public class ScenarioManagerBean implements ScenarioManager {

    private final ScenarioDao scenarios;
    private final UserDao users;
    private final ProjectService projects;
    private final PipelineService pipelines;
    private final PipelineExecutor executor;
    private final ScenarioCheck check;
    private final ArchiveKeeper archives;

    @Inject
    public ScenarioManagerBean(ScenarioDao scenarios, UserDao users, ProjectService projects, PipelineService pipelines,
            PipelineExecutor executor, LentData lent, ArchiveKeeper archives) {
        this.scenarios = scenarios;
        this.users = users;
        this.projects = projects;
        this.pipelines = pipelines;
        this.executor = executor;
        this.check = new ScenarioCheck(pipelines, executor, lent);
        this.archives = archives;
    }

    @Override
    public List<SavedScenario> list(String username, boolean admin, int offset, int limit) {
        return scenarios.find(whose(username, admin), offset, limit).stream().map(this::saved).toList();
    }

    @Override
    public long count(String username, boolean admin) {
        return scenarios.count(whose(username, admin));
    }

    private Long whose(String username, boolean admin) {
        return admin ? null : user(username).getId();
    }

    @Override
    public SavedScenario get(String username, boolean admin, long id) {
        return saved(visible(username, admin, id));
    }

    @Override
    public boolean isVisible(String username, boolean admin, long id) {
        return maySee(user(username), admin, scenarios.findById(id));
    }

    @Override
    public SavedScenario create(String username, boolean admin, ScenarioContent content) {
        Scenarios scenario = new Scenarios(user(username), content.name());
        fill(scenario, username, admin, content);
        scenarios.save(scenario);
        return saved(scenario);
    }

    @Override
    public SavedScenario update(String username, boolean admin, long id, ScenarioContent content,
            String why) {
        scenarios.lock(id); // before anything is read
        Scenarios scenario = changeable(username, admin, id);
        String before = content(scenario);
        fill(scenario, username, admin, content);
        store(scenario, before, why, username);
        return saved(scenario);
    }

    @Override
    public SavedScenario setReference(String username, boolean admin, long id, long runId) {
        scenarios.lock(id); // before anything is read
        Scenarios scenario = changeable(username, admin, id);
        ScenarioRuns run = scenarios.findRun(runId);
        if (run == null || run.getScenario().getId() != id) {
            throw invalid("runId", "scenario " + id + " has no run " + runId);
        }
        if (!ScenarioRunServiceBean.COMPLETED.equals(run.getStatus())) {
            throw new ConflictException("Run " + runId + " has no result: it is " + run.getStatus());
        }
        scenario.setGoldenRunId(runId);
        store(scenario);
        return saved(scenario);
    }

    @Override
    public void delete(String username, boolean admin, long id) {
        scenarios.lock(id); // before anything is read
        Scenarios scenario = visible(username, admin, id);
        Users user = user(username);
        if (!admin && !user.equals(scenario.getCreator()) && !owns(user, scenario.getProject())) {
            throw new ForbiddenException("Only its creator, the owner of the project or an ADMIN may delete scenario " + id);
        }
        scenarios.delete(scenario);
    }

    @Override
    public SavedScenario.Data addData(String username, boolean admin, long id, ScenarioContent.Data data) {
        scenarios.lock(id); // before anything is read
        Scenarios scenario = changeable(username, admin, id);
        if (scenario.getEntities().size() >= MAX_DATA) {
            throw invalid("data", "has already " + MAX_DATA + " elements");
        }
        if (!check.mayUse(scenario, data.ref(), check.program(scenario, Revision.FIXED))) {
            throw invalid("ref", notUsable(data.ref()));
        }
        String before = content(scenario);
        add(scenario, data);
        store(scenario, before, CHANGE, username);
        ScenarioEntities added = scenario.getEntities().get(scenario.getEntities().size() - 1);
        return new SavedScenario.Data(added.getId(), added.ref(), added.getRole(), true);
    }

    @Override
    public void removeData(String username, boolean admin, long id, long dataId) {
        scenarios.lock(id); // before anything is read
        Scenarios scenario = changeable(username, admin, id);
        String before = content(scenario);
        if (!scenario.getEntities().removeIf(entity -> entity.getId() == dataId)) {
            throw new NotFoundException("Scenario " + id + " has no data " + dataId);
        }
        store(scenario, before, CHANGE, username);
    }

    private void store(Scenarios scenario, String before, String why, String username) {
        archives.keep(Owner.scenario(scenario.getId()), before, content(scenario), why, user(username));
        store(scenario);
    }

    /** For the archive. */
    private static String content(Scenarios scenario) {
        PipelineRunRequest values = ScenarioCheck.request(scenario);
        return ArchiveContent.write(new ScenarioContent(scenario.getName(), scenario.getDescription(),
                scenario.getProject() == null ? null : scenario.getProject().getId(), scenario.getPipelineVersion(),
                scenario.getEntities().stream().map(one -> new ScenarioContent.Data(one.ref(), one.getRole())).toList(),
                values.config(), values.stackSnapshot()));
    }

    private void store(Scenarios scenario) {
        scenario.setUpdatedAt(Instant.now().truncatedTo(ChronoUnit.SECONDS));
        scenarios.update(scenario);
    }

    private void fill(Scenarios scenario, String username, boolean admin, ScenarioContent content) {
        Long before = scenario.getProject() == null ? null : scenario.getProject().getId();
        if (!Objects.equals(before, content.projectId())) { // who left the project keeps the scenario
            scenario.setProject(content.projectId() == null ? null
                    : projects.get(username, admin, content.projectId()));
        }
        scenario.setName(content.name());
        scenario.setDescription(content.description());
        scenario.setConfigJson(content.config().isEmpty() ? null : DataManagerServiceBean.write(content.config()));
        scenario.setStackJson(stackJson(content));
        executor.validate(ScenarioCheck.request(scenario, content.data().stream().map(ScenarioContent.Data::ref).toList()));
        ProgramToRun toRun = chooseVersion(scenario, content);

        Set<String> old = scenario.getEntities().stream().map(ScenarioEntities::ref).collect(Collectors.toSet());
        for (int i = 0; i < content.data().size(); i++) {
            String ref = content.data().get(i).ref();
            if (!old.contains(ref) && !check.mayUse(scenario, ref, toRun)) {
                throw invalid("data[" + i + "].ref", notUsable(ref));
            }
        }
        scenario.getEntities().clear();
        content.data().forEach(data -> add(scenario, data));
    }

    /** Without a version, the one in use now; none if the pipeline has no version yet. */
    private ProgramToRun chooseVersion(Scenarios scenario, ScenarioContent content) {
        if (scenario.getProject() == null) {
            if (content.pipelineVersion() != null) {
                throw invalid("pipelineVersion", "needs a projectId");
            }
            scenario.setPipelineVersion(null);
            return null;
        }
        ProgramToRun toRun = pipelines.find(scenario.getProject().getId(), content.pipelineVersion());
        if (toRun == null) {
            throw invalid("pipelineVersion", "the pipeline of project " + content.projectId() + " has no version "
                    + content.pipelineVersion());
        }
        scenario.setPipelineVersion(toRun.pipeline().version());
        return toRun;
    }

    private static void add(Scenarios scenario, ScenarioContent.Data data) {
        int colon = data.ref().indexOf(':');
        scenario.addEntity(data.ref().substring(0, colon).toUpperCase(Locale.ROOT),
                Long.parseLong(data.ref().substring(colon + 1)), data.role());
    }

    private static String notUsable(String ref) {
        return "there is no " + ref + " that the scenario can use";
    }

    /** The stack in an object, as in the payload of a job. */
    private static String stackJson(ScenarioContent content) {
        return content.stackSnapshot().isEmpty() ? null : DataManagerServiceBean.write(Map.of(
                PipelineRunRequest.STACK_SNAPSHOT, new PipelineRunRequest(1, null, List.of(), Map.of(),
                        content.stackSnapshot()).toPayload().get(PipelineRunRequest.STACK_SNAPSHOT)));
    }

    private SavedScenario saved(Scenarios scenario) {
        ProgramToRun toRun = check.program(scenario, Revision.FIXED);
        List<SavedScenario.Data> data = scenario.getEntities().stream().map(entity -> new SavedScenario.Data(
                entity.getId(), entity.ref(), entity.getRole(), check.mayUse(scenario, entity.ref(), toRun))).toList();
        PipelineRunRequest request = ScenarioCheck.request(scenario);
        List<String> missing = check.missing(scenario, toRun).stream().map(ErrorDetail::field).toList();
        return new SavedScenario(scenario.getId(), scenario.getName(), scenario.getDescription(),
                scenario.getProject() == null ? null : scenario.getProject().getId(), scenario.getPipelineVersion(), data,
                request.config(), request.stackSnapshot(), missing, scenario.getGoldenRunId(),
                scenario.getCreator() == null ? null : scenario.getCreator().getId(), scenario.getCreatedAt(),
                scenario.getUpdatedAt());
    }

    private Scenarios visible(String username, boolean admin, long id) {
        Scenarios scenario = scenarios.findById(id);
        if (!maySee(user(username), admin, scenario)) {
            throw new NotFoundException("Scenario not found: " + id);
        }
        return scenario;
    }

    private boolean maySee(Users user, boolean admin, Scenarios scenario) {
        return scenario != null && (admin || user.equals(scenario.getCreator()) || scenario.getProject() != null
                && projects.isVisible(user.getUsername(), false, scenario.getProject().getId()));
    }

    private Scenarios changeable(String username, boolean admin, long id) {
        Scenarios scenario = visible(username, admin, id);
        Users user = user(username);
        boolean orphan = scenario.getCreator() == null && owns(user, scenario.getProject());
        if (!admin && !user.equals(scenario.getCreator()) && !orphan) {
            throw new ForbiddenException("Only its creator or an ADMIN may change scenario " + id);
        }
        return scenario;
    }

    private static boolean owns(Users user, Projects project) {
        return project != null && ProjectAccessPolicy.mayManage(false, user.getId(), project.getOwner().getId());
    }

    private Users user(String username) {
        Users user = username == null ? null : users.findByUsername(username);
        if (user == null) {
            throw new UnauthorizedException("Missing, invalid or expired token"); // deleted after the login
        }
        return user;
    }

    private static ValidationFailedException invalid(String field, String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail(field, message)));
    }
}
