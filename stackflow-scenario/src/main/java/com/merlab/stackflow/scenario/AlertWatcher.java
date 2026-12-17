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

import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.domain.merlynix.ProgramAlert;
import com.merlab.stackflow.jobs.OrchestratorService;
import com.merlab.stackflow.pipeline.AlertRuleEvaluator;
import com.merlab.stackflow.pipeline.StreamResult;
import com.merlab.stackflow.pipeline.StreamService;
import com.merlab.stackflow.ports.ServerMetrics;
import com.merlab.stackflow.storage.dao.AlertDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.AlertEvents;
import com.merlab.stackflow.storage.entity.AlertRules;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Compares every result of a stream with its rules and raises the alerts (I3.2). It runs in the thread of the stream,
 * after the result is stored; an error here never stops the stream.
 */
@ApplicationScoped
public class AlertWatcher {

    private static final Logger LOG = Logger.getLogger(AlertWatcher.class.getName());

    /** Size of the column {@code action_error}. */
    private static final int MAX_ERROR = 1000;
    private static final int MAX_MESSAGE = 500;

    private final AlertDao alerts;
    private final UserDao users;
    private final StreamService streams;
    private final AlertBus bus;
    private final OrchestratorService orchestrator;
    private final ScenarioRunService scenarioRuns;
    private final UseCaseRunService useCaseRuns;
    private final ServerMetrics server;
    /** Of the last look at the server, for the conditions that look back. */
    private Map<String, Double> before = Map.of();

    @Inject
    public AlertWatcher(AlertDao alerts, UserDao users, StreamService streams, AlertBus bus,
            OrchestratorService orchestrator, ScenarioRunService scenarioRuns, UseCaseRunService useCaseRuns,
            ServerMetrics server) {
        this.server = server;
        this.alerts = alerts;
        this.users = users;
        this.streams = streams;
        this.bus = bus;
        this.orchestrator = orchestrator;
        this.scenarioRuns = scenarioRuns;
        this.useCaseRuns = useCaseRuns;
    }

    void onResult(@Observes StreamResult result) {
        if (result.errorCode() != null) {
            return;
        }
        try {
            if (!result.alerts().isEmpty()) {
                programs(result);
            }
            for (AlertRules rule : alerts.findRulesOfStream(result.streamId())) {
                check(rule, result);
            }
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "The alert rules of stream " + result.streamId() + " could not be checked", e);
        }
    }

    /** What the Merlynix programs of the stream say, for who has created it (N2.2). */
    private void programs(StreamResult result) {
        long creator = streams.get(null, true, result.streamId()).createdBy();
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        for (ProgramAlert alert : result.alerts()) {
            alerts.saveAlert(AlertEvents.ofProgram(creator, alert.program(), result.streamId(), result.windowIndex(),
                    alert.signal(), cut(alert.message()), now));
        }
        bus.publish();
    }

    /** Compares the numbers of the server with the rules that have no stream (K1.4). The host calls it again and again. */
    public synchronized void checkServer() {
        try {
            List<AlertRules> rules = alerts.findRulesOfServer();
            if (rules.isEmpty()) {
                before = Map.of();
                return;
            }
            Map<String, Double> now = server.metrics();
            for (AlertRules rule : rules) {
                Double value = AlertRuleEvaluator.crossed(rule.getCondition(), rule.getThreshold(),
                        now.get(rule.getMetric()), before.get(rule.getMetric()));
                Users user = users.findById(rule.getCreatorId());
                if (value != null && user != null && isAdmin(user)) {
                    raise(rule, user, null, value);
                }
            }
            before = now;
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "The alert rules of the server could not be checked", e);
        }
    }

    /** The column has 500 letters. */
    private static String cut(String message) {
        return message.length() <= MAX_MESSAGE ? message : message.substring(0, MAX_MESSAGE);
    }

    private void check(AlertRules rule, StreamResult result) {
        Users user = users.findById(rule.getCreatorId());
        Double previous = AlertRuleEvaluator.looksBack(rule.getCondition()) ? AlertRuleEvaluator.value(rule.getMetric(),
                before(result)) : null;
        Double value = AlertRuleEvaluator.crossed(rule.getCondition(), rule.getThreshold(),
                AlertRuleEvaluator.value(rule.getMetric(), result), previous);
        if (value != null && user != null && maySee(user, result.streamId())) {
            raise(rule, user, result.windowIndex(), value);
        }
    }

    /** @param window {@code null} for a rule of the server */
    private void raise(AlertRules rule, Users user, Long window, double value) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        if (AlertRuleEvaluator.resting(alerts.lastAlert(rule.getId()), rule.getCooldownSeconds(), now)) {
            return;
        }
        AlertEvents alert = new AlertEvents(user.getId(), rule.getId(), rule.getName(), rule.getStreamId(),
                window, rule.getMetric(), rule.getCondition(), rule.getThreshold(), value, rule.getSeverity(),
                AlertRuleEvaluator.message(rule.getMetric(), rule.getCondition(), rule.getThreshold(), value),
                rule.getSignal(), now);
        alerts.saveAlert(alert);
        act(rule, user, alert.getId());
        bus.publish();
    }

    /** Starts what the rule wants (DA-020), with the rights of its creator. The alert stays, whatever happens here. */
    private void act(AlertRules rule, Users user, long alert) {
        if (rule.getScenarioId() == null && rule.getUseCaseId() == null) {
            return;
        }
        String name = user.getUsername();
        boolean admin = isAdmin(user);
        String cause = "alert-" + alert;
        List<String> errors = new ArrayList<>();
        String scenarioJob = null;
        if (rule.getScenarioId() != null) {
            long id = rule.getScenarioId();
            scenarioJob = job(orchestrator.triggerEvent(cause, JobType.ML_SCENARIO,
                    new ScenarioRunOrder(List.of(id), Revision.FIXED).toPayload(), name,
                    () -> scenarioRuns.checkOne(name, admin, id, Revision.FIXED)), "Scenario " + id, errors);
        }
        String useCaseJob = null;
        if (rule.getUseCaseId() != null) {
            long id = rule.getUseCaseId();
            useCaseJob = job(orchestrator.triggerEvent(cause, JobType.ML_USE_CASE, new UseCaseRunOrder(id).toPayload(), name,
                    () -> useCaseRuns.check(name, admin, id)), "Use case " + id, errors);
        }
        String error = errors.isEmpty() ? null : String.join("; ", errors);
        alerts.setActions(alert, scenarioJob, useCaseJob,
                error == null || error.length() <= MAX_ERROR ? error : error.substring(0, MAX_ERROR));
    }

    private static String job(OrchestratorService.Triggered triggered, String what, List<String> errors) {
        if (triggered.job() == null) {
            errors.add(what + ": " + triggered.error());
            return null;
        }
        return triggered.job().toString();
    }

    /** The window before; {@code null} if there is none any more. */
    private StreamResult before(StreamResult result) {
        return streams.resultsAfter(null, true, result.streamId(), result.windowIndex() - 2, 1).stream()
                .filter(one -> one.windowIndex() == result.windowIndex() - 1).findFirst().orElse(null);
    }

    /** Who has left the project gets no more alerts of its streams. */
    private boolean maySee(Users user, long streamId) {
        try {
            streams.get(user.getUsername(), isAdmin(user), streamId);
            return true;
        } catch (NotFoundException e) {
            return false;
        }
    }

    private static boolean isAdmin(Users user) {
        return user.getRolesList().stream().anyMatch(role -> "ADMIN".equals(role.getName()));
    }
}
