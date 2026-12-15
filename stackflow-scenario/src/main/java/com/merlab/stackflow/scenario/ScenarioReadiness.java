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
import com.merlab.stackflow.pipeline.PipelineRunRequest;
import com.merlab.stackflow.pipeline.ProgramToRun;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Whether a user can run a scenario now (GSM6.1).
 *
 * @param missing what is missing; only for {@code NOT_READY}
 * @param toRun   the program; only for {@code READY}
 * @param request what would run, with its version; only for {@code READY}
 */
public record ScenarioReadiness(long scenarioId, State state, List<ErrorDetail> missing, ProgramToRun toRun,
        PipelineRunRequest request) {

    /** The names of {@code ScenarioSkippedDTO}, and {@code READY}. */
    public enum State {
        READY,
        NOT_READY,
        /** There is none, or the user may not see it. */
        NOT_FOUND,
        /** The user sees it, but is no longer a member of the project. */
        FORBIDDEN
    }

    static ScenarioReadiness refused(long scenarioId, State state) {
        return new ScenarioReadiness(scenarioId, state, List.of(), null, null);
    }

    public boolean ready() {
        return state == State.READY;
    }

    /** Why it cannot run. */
    public String message() {
        return switch (state) {
            case READY -> "Scenario " + scenarioId + " is ready";
            case NOT_READY -> "Scenario " + scenarioId + " is not ready; missing: "
                    + missing.stream().map(ErrorDetail::field).collect(Collectors.joining(", "));
            case NOT_FOUND -> "Scenario not found: " + scenarioId;
            case FORBIDDEN -> "Only a member of its project or an ADMIN may run scenario " + scenarioId;
        };
    }
}
