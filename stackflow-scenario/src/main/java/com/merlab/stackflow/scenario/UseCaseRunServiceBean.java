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

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ErrorCode;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.pipeline.PipelineRunRequest;
import com.merlab.stackflow.scenario.UseCaseRunner.Failure;
import com.merlab.stackflow.scenario.UseCaseRunner.Result;
import com.merlab.stackflow.storage.dao.UseCaseDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.data.DataManagerServiceBean;
import com.merlab.stackflow.storage.entity.UseCaseRunSteps;
import com.merlab.stackflow.storage.entity.UseCaseRuns;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Map;

/** {@link UseCaseRunService}. {@link UseCaseService} decides who sees a use case and what it needs. */
@ApplicationScoped
@Transactional
public class UseCaseRunServiceBean implements UseCaseRunService {

    private static final String RUNNING = "RUNNING";
    private static final String REFS = "refs";

    private final UseCaseService useCases;
    private final UseCaseDao dao;
    private final UserDao users;

    @Inject
    public UseCaseRunServiceBean(UseCaseService useCases, UseCaseDao dao, UserDao users) {
        this.useCases = useCases;
        this.dao = dao;
        this.users = users;
    }

    @Override
    public void check(String username, boolean admin, long id) {
        SavedUseCase useCase = useCases.get(username, admin, id);
        if (!useCase.ready()) {
            throw new ConflictException(notReady(useCase), useCase.missing().stream()
                    .map(field -> new ErrorDetail(field, "is missing")).toList());
        }
    }

    private static String notReady(SavedUseCase useCase) {
        return "Use case " + useCase.id() + " is not ready; missing: " + String.join(", ", useCase.missing());
    }

    @Override
    public Started start(String username, boolean admin, long id, String jobId) {
        if (!useCases.isVisible(username, admin, id)) {
            return new Started(null, null, new Failure(ErrorCode.NOT_FOUND.name(), "Use case not found: " + id));
        }
        SavedUseCase useCase = useCases.get(username, admin, id);
        UseCaseContent content = useCase.content();
        List<UseCaseStep> steps = content.steps();
        String output = content.output() != null || steps.isEmpty() ? content.output() : steps.get(steps.size() - 1).name();
        UseCaseRuns run = new UseCaseRuns(dao.findById(id), jobId, users.findByUsername(username),
                DataManagerServiceBean.write(content.config()), output, ScenarioRunServiceBean.now());
        steps.forEach(step -> run.addStep(step.name(), DataManagerServiceBean.write(step.toMap())));
        Failure refused = useCase.ready() ? null : new Failure(ErrorCode.CONFLICT.name(), notReady(useCase));
        if (refused != null) {
            run.fail(refused.code(), ScenarioRunServiceBean.cut(refused.message()), ScenarioRunServiceBean.now());
        }
        dao.save(run);
        return new Started(run.getId(), content, refused);
    }

    @Override
    public void stepStarted(long runId, int index) {
        UseCaseRuns run = running(runId);
        if (run != null) {
            run.getSteps().get(index).start(ScenarioRunServiceBean.now());
            dao.update(run);
        }
    }

    @Override
    public void stepCompleted(long runId, int index, Result result) {
        UseCaseRuns run = running(runId);
        if (run == null) {
            return;
        }
        UseCaseRunSteps step = run.getSteps().get(index);
        if (result.comparison() == null) {
            step.setResult(DataManagerServiceBean.write(result.stack().stream().map(PipelineRunRequest::toMap).toList()),
                    DataManagerServiceBean.write(result.metrics()),
                    result.saved().isEmpty() ? null : DataManagerServiceBean.write(Map.of(REFS, result.saved())));
        } else {
            Map<String, Object> comparison = result.comparison().toMap();
            comparison.keySet().retainAll(List.of("equal", "differenceCount", "differences", "tolerance"));
            step.setComparison(DataManagerServiceBean.write(comparison));
        }
        step.setScenarioRunId(result.scenarioRunId());
        step.complete(ScenarioRunServiceBean.now());
        dao.update(run);
    }

    @Override
    public void stepFailed(long runId, int index, Failure failure, Long scenarioRunId) {
        UseCaseRuns run = running(runId);
        if (run == null) {
            return;
        }
        UseCaseRunSteps step = run.getSteps().get(index);
        step.setScenarioRunId(scenarioRunId);
        step.fail(failure.code(), ScenarioRunServiceBean.cut(failure.message()), ScenarioRunServiceBean.now());
        run.fail(failure.code(), ScenarioRunServiceBean.cut("Step " + step.getName() + ": " + failure.message()),
                ScenarioRunServiceBean.now());
        dao.update(run);
    }

    @Override
    public boolean complete(long runId) {
        UseCaseRuns run = running(runId);
        if (run == null) {
            return false;
        }
        run.complete(ScenarioRunServiceBean.now());
        dao.update(run);
        return true;
    }

    private UseCaseRuns running(long runId) {
        dao.lockRun(runId); // before anything is read: the end of the job may close it at the same time
        UseCaseRuns run = dao.findRun(runId);
        return run != null && RUNNING.equals(run.getStatus()) ? run : null;
    }

    @Override
    public void closeLeftBehind(String jobId) {
        dao.closeRuns(jobId, ScenarioRunServiceBean.now());
    }

    @Override
    public List<SavedUseCaseRun> history(String username, boolean admin, long id, int offset, int limit) {
        mustSee(username, admin, id);
        return dao.findRuns(id, offset, limit).stream().map(UseCaseRunServiceBean::saved).toList();
    }

    @Override
    public long countHistory(String username, boolean admin, long id) {
        mustSee(username, admin, id);
        return dao.countRuns(id);
    }

    @Override
    public SavedUseCaseRun get(String username, boolean admin, long id, long runId) {
        mustSee(username, admin, id);
        UseCaseRuns run = dao.findRun(runId);
        if (run == null || run.getUseCase().getId() != id) {
            throw new NotFoundException("Use case " + id + " has no run " + runId);
        }
        return saved(run);
    }

    private void mustSee(String username, boolean admin, long id) {
        if (!useCases.isVisible(username, admin, id)) {
            throw new NotFoundException("Use case not found: " + id);
        }
    }

    private static SavedUseCaseRun saved(UseCaseRuns run) {
        return new SavedUseCaseRun(run.getId(), run.getUseCase().getId(), run.getJobId(), run.getStatus(),
                run.getUser() == null ? null : run.getUser().getId(), DataManagerServiceBean.object(run.getConfigJson()),
                run.getOutputStep(), run.getSteps().stream().map(UseCaseRunServiceBean::saved).toList(),
                run.getErrorCode(), run.getErrorMessage(), run.getStartedAt(), run.getFinishedAt());
    }

    @SuppressWarnings("unchecked") // written by stepCompleted
    private static SavedUseCaseRun.Step saved(UseCaseRunSteps step) {
        return new SavedUseCaseRun.Step(UseCaseStep.of(DataManagerServiceBean.object(step.getStepJson())),
                step.getStatus(), step.getScenarioRunId(),
                step.getOutputsJson() == null ? null : DataManagerServiceBean.list(step.getOutputsJson()),
                step.getMetricsJson() == null ? null : ScenarioRunServiceBean.metrics(step.getMetricsJson()),
                step.getSavedJson() == null ? null
                        : (List<String>) DataManagerServiceBean.object(step.getSavedJson()).get(REFS),
                step.getComparisonJson() == null ? null : DataManagerServiceBean.object(step.getComparisonJson()),
                step.getErrorCode(), step.getErrorMessage(), step.getStartedAt(), step.getFinishedAt());
    }
}
