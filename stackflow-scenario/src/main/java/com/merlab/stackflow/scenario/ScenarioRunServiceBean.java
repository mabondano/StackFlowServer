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

import com.merlab.stackflow.application.project.ProjectService;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ErrorCode;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ForbiddenException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.pipeline.LentData;
import com.merlab.stackflow.pipeline.PipelineExecutor;
import com.merlab.stackflow.pipeline.PipelineRun;
import com.merlab.stackflow.pipeline.PipelineRun.UsedData;
import com.merlab.stackflow.pipeline.PipelineRunRequest;
import com.merlab.stackflow.pipeline.PipelineService;
import com.merlab.stackflow.pipeline.ProgramToRun;
import com.merlab.stackflow.storage.dao.ScenarioDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.data.DataManagerServiceBean;
import com.merlab.stackflow.storage.entity.ScenarioRuns;
import com.merlab.stackflow.storage.entity.Scenarios;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** {@link ScenarioRunService}. {@link ScenarioManager} decides who sees a scenario, {@link ScenarioCheck} what it needs. */
@ApplicationScoped
@Transactional
public class ScenarioRunServiceBean implements ScenarioRunService {

    static final String COMPLETED = "COMPLETED";

    private static final String FAILED = "FAILED";
    private static final String RUNNING = "RUNNING";

    /** Size of the column {@code error_message}. */
    private static final int MAX_MESSAGE = 1024;

    private final ScenarioManager manager;
    private final ScenarioDao scenarios;
    private final UserDao users;
    private final ProjectService projects;
    private final PipelineExecutor executor;
    private final ScenarioCheck check;

    @Inject
    public ScenarioRunServiceBean(ScenarioManager manager, ScenarioDao scenarios, UserDao users, ProjectService projects,
            PipelineService pipelines, PipelineExecutor executor, LentData lent) {
        this.manager = manager;
        this.scenarios = scenarios;
        this.users = users;
        this.projects = projects;
        this.executor = executor;
        this.check = new ScenarioCheck(pipelines, executor, lent);
    }

    @Override
    public ScenarioReadiness check(String username, boolean admin, long id, Revision revision) {
        if (!manager.isVisible(username, admin, id)) {
            return ScenarioReadiness.refused(id, ScenarioReadiness.State.NOT_FOUND);
        }
        Scenarios scenario = scenarios.findById(id);
        if (scenario.getProject() != null && !projects.isVisible(username, admin, scenario.getProject().getId())) {
            return ScenarioReadiness.refused(id, ScenarioReadiness.State.FORBIDDEN);
        }
        ProgramToRun toRun = check.program(scenario, revision);
        PipelineRunRequest request = ScenarioCheck.request(scenario);
        Map<String, ErrorDetail> missing = new LinkedHashMap<>(); // of the scenario, and of the user who runs it
        check.missing(scenario, toRun).forEach(one -> missing.putIfAbsent(one.field(), one));
        if (toRun != null) {
            executor.missing(username, admin, toRun, request).forEach(one -> missing.putIfAbsent(one.field(), one));
        }
        if (!missing.isEmpty()) {
            return new ScenarioReadiness(id, ScenarioReadiness.State.NOT_READY, List.copyOf(missing.values()), null, null);
        }
        return new ScenarioReadiness(id, ScenarioReadiness.State.READY, List.of(), toRun,
                request.withVersion(toRun.pipeline().version()));
    }

    @Override
    public void checkOne(String username, boolean admin, long id, Revision revision) {
        ScenarioReadiness readiness = check(username, admin, id, revision);
        switch (readiness.state()) {
            case READY -> { }
            case NOT_FOUND -> throw new NotFoundException(readiness.message());
            case FORBIDDEN -> throw new ForbiddenException(readiness.message());
            case NOT_READY -> throw new ConflictException(readiness.message(), readiness.missing());
        }
    }

    @Override
    public Batch checkMany(String username, boolean admin, ScenarioRunOrder order) {
        List<Long> accepted = new ArrayList<>();
        List<ScenarioReadiness> skipped = new ArrayList<>();
        for (long id : order.scenarioIds()) {
            ScenarioReadiness readiness = check(username, admin, id, order.revision());
            if (readiness.ready()) {
                accepted.add(id);
            } else {
                skipped.add(readiness);
            }
        }
        if (accepted.isEmpty()) {
            throw new ConflictException("None of the scenarios can run", skipped.stream().map(one -> new ErrorDetail(
                    "scenario:" + one.scenarioId(), one.state() + (one.missing().isEmpty() ? "" : ": " + one.missing()
                            .stream().map(ErrorDetail::field).collect(Collectors.joining(", "))))).toList());
        }
        return new Batch(accepted, skipped);
    }

    @Override
    public Started start(String username, boolean admin, long id, Revision revision, String jobId) {
        ScenarioReadiness readiness = check(username, admin, id, revision);
        if (readiness.state() == ScenarioReadiness.State.NOT_FOUND) {
            return new Started(null, null, readiness);
        }
        Scenarios scenario = scenarios.findById(id);
        ScenarioRuns run = new ScenarioRuns(scenario, jobId, users.findByUsername(username), now());
        PipelineRunRequest request = ScenarioCheck.request(scenario);
        run.setInputs(DataManagerServiceBean.write(request.config()), null);
        if (readiness.ready()) {
            run.setProgram(request.projectId(), readiness.request().version(), revision.name(),
                    steps(readiness.toRun().pipeline().program()));
        } else {
            run.setProgram(scenario.getProject() == null ? null : scenario.getProject().getId(), null, revision.name(),
                    null);
            run.stop(FAILED, code(readiness).name(), cut(readiness.message()), now());
        }
        scenarios.save(run);
        return new Started(run.getId(), readiness.request(), readiness);
    }

    /** The code that a direct call would have had. */
    static ErrorCode code(ScenarioReadiness readiness) {
        return switch (readiness.state()) {
            case NOT_FOUND -> ErrorCode.NOT_FOUND;
            case FORBIDDEN -> ErrorCode.FORBIDDEN;
            default -> ErrorCode.CONFLICT;
        };
    }

    @Override
    public boolean complete(long runId, PipelineRun run) {
        ScenarioRuns stored = running(runId);
        if (stored == null) {
            return false;
        }
        stored.setInputs(stored.getConfigJson(), DataManagerServiceBean.write(run.data().stream()
                .map(used -> Map.of("ref", used.ref(), "sha256", used.sha256())).toList()));
        stored.complete(DataManagerServiceBean.write(run.outcome().stack().stream().map(PipelineRunRequest::toMap)
                .toList()), DataManagerServiceBean.write(run.outcome().metrics()), now());
        scenarios.update(stored);
        return true;
    }

    @Override
    public void fail(long runId, String code, String message) {
        ScenarioRuns stored = running(runId);
        if (stored != null) {
            stored.stop(FAILED, code, cut(message), now());
            scenarios.update(stored);
        }
    }

    private ScenarioRuns running(long runId) {
        scenarios.lockRun(runId); // before anything is read: the end of the job may close it at the same time
        ScenarioRuns run = scenarios.findRun(runId);
        return run != null && RUNNING.equals(run.getStatus()) ? run : null;
    }

    @Override
    public void closeLeftBehind(String jobId) {
        scenarios.closeRuns(jobId, now());
    }

    @Override
    public List<SavedRun> history(String username, boolean admin, long id, int offset, int limit) {
        mustSee(username, admin, id);
        return scenarios.findRuns(id, offset, limit).stream().map(ScenarioRunServiceBean::saved).toList();
    }

    @Override
    public long countHistory(String username, boolean admin, long id) {
        mustSee(username, admin, id);
        return scenarios.countRuns(id);
    }

    @Override
    public Comparison compare(String username, boolean admin, long id, long runA, long runB, double tolerance) {
        mustSee(username, admin, id);
        return ScenarioComparator.compare(result(id, runA), result(id, runB), tolerance);
    }

    @Override
    public Comparison compareToReference(long id, long runId, double tolerance) {
        Scenarios scenario = scenarios.findById(id);
        if (scenario == null || scenario.getGoldenRunId() == null) {
            throw new ConflictException("Scenario " + id + " has no reference run");
        }
        return ScenarioComparator.compare(result(id, scenario.getGoldenRunId()), result(id, runId), tolerance);
    }

    private SavedRun result(long scenarioId, long runId) {
        ScenarioRuns run = scenarios.findRun(runId);
        if (run == null || run.getScenario().getId() != scenarioId) {
            throw new NotFoundException("Scenario " + scenarioId + " has no run " + runId);
        }
        if (!COMPLETED.equals(run.getStatus())) {
            throw new ConflictException("Run " + runId + " has no result: it is " + run.getStatus());
        }
        return saved(run);
    }

    @Override
    public List<Long> withReference(String username, boolean admin) {
        int max = ScenarioRunOrder.MAX_SCENARIOS;
        Users user = username == null ? null : users.findByUsername(username);
        if (!admin && user == null) {
            throw new UnauthorizedException("Missing, invalid or expired token"); // deleted after the login
        }
        List<Long> ids = scenarios.findWithReference(admin ? null : user.getId(), max + 1);
        if (ids.isEmpty()) {
            throw new ConflictException("No scenario has a reference run");
        }
        if (ids.size() > max) {
            throw new ConflictException("More than " + max + " scenarios have a reference run; run them in parts");
        }
        return ids;
    }

    private void mustSee(String username, boolean admin, long id) {
        if (!manager.isVisible(username, admin, id)) {
            throw new NotFoundException("Scenario not found: " + id);
        }
    }

    private static SavedRun saved(ScenarioRuns run) {
        return new SavedRun(run.getId(), run.getScenario().getId(), run.getJobId(), run.getStatus(),
                run.getUser() == null ? null : run.getUser().getId(), run.getProjectId(), run.getPipelineVersion(),
                run.getRevision(), DataManagerServiceBean.list(run.getStepsJson()).stream()
                        .map(ScenarioRunServiceBean::step).toList(),
                DataManagerServiceBean.object(run.getConfigJson()),
                DataManagerServiceBean.list(run.getDataJson()).stream()
                        .map(used -> new UsedData((String) used.get("ref"), (String) used.get("sha256"))).toList(),
                outputs(run), metrics(run.getMetricsJson()), run.getErrorCode(), run.getErrorMessage(),
                run.getStartedAt(), run.getFinishedAt());
    }

    @SuppressWarnings("unchecked") // written by steps()
    private static PipelineStep step(Map<String, Object> step) {
        return new PipelineStep(StepKind.valueOf((String) step.get("kind")), (String) step.get("operation"),
                (Map<String, Object>) step.get("params"));
    }

    /** v1 stored only a text. */
    private static List<Map<String, Object>> outputs(ScenarioRuns run) {
        if (run.getOutputsJson() != null) {
            return DataManagerServiceBean.list(run.getOutputsJson());
        }
        return run.getResult() == null ? null : List.of(Map.of("type", "TEXT", "value", run.getResult()));
    }

    /** NaN is a text in JSON. */
    private static Map<String, Double> metrics(String json) {
        Map<String, Double> metrics = new LinkedHashMap<>();
        DataManagerServiceBean.object(json).forEach((name, value) -> metrics.put(name,
                Double.valueOf(String.valueOf(value))));
        return metrics;
    }

    private static String steps(PipelineDefinition program) {
        return DataManagerServiceBean.write(program.steps().stream().map(step -> Map.of("kind", step.kind().name(),
                "operation", step.operation(), "params", step.params())).toList());
    }

    private static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.SECONDS);
    }

    private static String cut(String message) {
        return message != null && message.length() > MAX_MESSAGE ? message.substring(0, MAX_MESSAGE) : message;
    }
}
