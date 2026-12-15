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

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.pipeline.LentData;
import com.merlab.stackflow.pipeline.PipelineExecutor;
import com.merlab.stackflow.pipeline.PipelineRunRequest;
import com.merlab.stackflow.pipeline.PipelineService;
import com.merlab.stackflow.pipeline.ProgramToRun;
import com.merlab.stackflow.storage.data.DataManagerServiceBean;
import com.merlab.stackflow.storage.entity.ScenarioEntities;
import com.merlab.stackflow.storage.entity.Scenarios;
import com.merlab.stackflow.storage.entity.Users;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What a stored scenario would run and what it still needs (GSM5.2). It asks for the creator of the scenario, so that its
 * state is the same for everybody who sees it.
 */
class ScenarioCheck {

    private static final String ADMIN = "ADMIN";

    private final PipelineService pipelines;
    private final PipelineExecutor executor;
    private final LentData lent;

    ScenarioCheck(PipelineService pipelines, PipelineExecutor executor, LentData lent) {
        this.pipelines = pipelines;
        this.executor = executor;
        this.lent = lent;
    }

    /** @return {@code null} without a project */
    ProgramToRun program(Scenarios scenario, Revision revision) {
        return scenario.getProject() == null ? null : pipelines.find(scenario.getProject().getId(),
                revision == Revision.LATEST ? null : scenario.getPipelineVersion());
    }

    boolean mayUse(Scenarios scenario, String ref, ProgramToRun toRun) {
        return lent.mayUse(ref, creator(scenario), isAdmin(scenario.getCreator()), toRun);
    }

    /** Empty if it can run. */
    List<ErrorDetail> missing(Scenarios scenario, ProgramToRun toRun) {
        if (toRun != null) {
            return executor.missing(creator(scenario), isAdmin(scenario.getCreator()), toRun, request(scenario));
        }
        List<ErrorDetail> missing = new ArrayList<>();
        missing.add(new ErrorDetail("projectId", "the scenario has no project"));
        refs(scenario).stream().distinct().filter(ref -> !mayUse(scenario, ref, null))
                .forEach(ref -> missing.add(new ErrorDetail(ref, "does not exist, or the scenario cannot use it")));
        return missing;
    }

    private static List<String> refs(Scenarios scenario) {
        return scenario.getEntities().stream().map(ScenarioEntities::ref).toList();
    }

    private static String creator(Scenarios scenario) {
        return scenario.getCreator() == null ? null : scenario.getCreator().getUsername();
    }

    static boolean isAdmin(Users user) {
        return user != null && user.getRolesList().stream().anyMatch(role -> ADMIN.equals(role.getName()));
    }

    static PipelineRunRequest request(Scenarios scenario) {
        return request(scenario, refs(scenario));
    }

    /** What would run; a scenario without a project has the id 0 there. */
    static PipelineRunRequest request(Scenarios scenario, List<String> refs) {
        Map<String, Object> stack = new LinkedHashMap<>(DataManagerServiceBean.object(scenario.getStackJson()));
        stack.put(PipelineRunRequest.PROJECT_ID, 1);
        return new PipelineRunRequest(scenario.getProject() == null ? 0 : scenario.getProject().getId(),
                scenario.getPipelineVersion(), refs, DataManagerServiceBean.object(scenario.getConfigJson()),
                PipelineRunRequest.of(stack).stackSnapshot());
    }
}
