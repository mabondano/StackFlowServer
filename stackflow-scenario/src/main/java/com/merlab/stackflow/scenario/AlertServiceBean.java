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
import com.merlab.stackflow.domain.error.ForbiddenException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.pipeline.StreamService;
import com.merlab.stackflow.ports.ServerMetrics;
import com.merlab.stackflow.storage.dao.AlertDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.AlertEvents;
import com.merlab.stackflow.storage.entity.AlertRules;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

/** {@link AlertService}. */
@ApplicationScoped
@Transactional
public class AlertServiceBean implements AlertService {

    private static final String ACKNOWLEDGED = "ACKNOWLEDGED";

    private final AlertDao alerts;
    private final UserDao users;
    private final StreamService streams;
    private final ScenarioManager scenarios;
    private final UseCaseService useCases;
    private final ServerMetrics server;

    @Inject
    public AlertServiceBean(AlertDao alerts, UserDao users, StreamService streams, ScenarioManager scenarios,
            UseCaseService useCases, ServerMetrics server) {
        this.server = server;
        this.alerts = alerts;
        this.users = users;
        this.streams = streams;
        this.scenarios = scenarios;
        this.useCases = useCases;
    }

    @Override
    public List<AlertRules> rules(String username, boolean admin) {
        return alerts.findRules(whose(username, admin));
    }

    @Override
    public AlertRules rule(String username, boolean admin, long id) {
        AlertRules rule = alerts.findRule(id);
        if (rule == null || !admin && !user(username).getId().equals(rule.getCreatorId())) {
            throw new NotFoundException("Alert rule not found: " + id);
        }
        return rule;
    }

    @Override
    public AlertRules createRule(String username, boolean admin, AlertRuleContent content) {
        AlertRules rule = new AlertRules(user(username).getId());
        fill(rule, username, admin, content);
        alerts.saveRule(rule);
        return rule;
    }

    @Override
    public AlertRules updateRule(String username, boolean admin, long id, AlertRuleContent content) {
        AlertRules rule = rule(username, admin, id);
        fill(rule, username, admin, content);
        alerts.updateRule(rule);
        return rule;
    }

    private void fill(AlertRules rule, String username, boolean admin, AlertRuleContent content) {
        if (content.streamId() == null) {
            checkServerRule(admin, content.metric());
        } else {
            try {
                streams.get(username, admin, content.streamId());
            } catch (NotFoundException e) {
                throw invalid("streamId", "there is no stream " + content.streamId() + " that you can see");
            }
        }
        if (content.scenarioId() != null && !scenarios.isVisible(username, admin, content.scenarioId())) {
            throw invalid("scenarioId", "there is no scenario " + content.scenarioId() + " that you can see");
        }
        if (content.useCaseId() != null && !useCases.isVisible(username, admin, content.useCaseId())) {
            throw invalid("useCaseId", "there is no use case " + content.useCaseId() + " that you can see");
        }
        rule.setName(content.name());
        rule.setStreamId(content.streamId());
        rule.setMetric(content.metric());
        rule.setCondition(content.condition());
        rule.setThreshold(content.threshold());
        rule.setSeverity(content.severity());
        rule.setCooldownSeconds(content.cooldownSeconds());
        rule.setEnabled(content.enabled());
        rule.setSignal(content.signal());
        rule.setScenarioId(content.scenarioId());
        rule.setUseCaseId(content.useCaseId());
    }

    /** The numbers of the server are for administrators, like {@code GET /admin/metrics} (K1.4). */
    private void checkServerRule(boolean admin, String metric) {
        if (!admin) {
            throw new ForbiddenException("A rule without streamId watches the server and needs the role ADMIN");
        }
        Set<String> names = server.metrics().keySet();
        if (!names.contains(metric)) {
            throw invalid("metric", "without streamId it must be a metric of the server: " + String.join(", ", names));
        }
    }

    @Override
    public void deleteRule(String username, boolean admin, long id) {
        alerts.deleteRule(rule(username, admin, id));
    }

    @Override
    public List<AlertEvents> alerts(String username, boolean admin, String state, Instant from, int offset, int limit) {
        return alerts.findAlerts(whose(username, admin), state, from, offset, limit);
    }

    @Override
    public long countAlerts(String username, boolean admin, String state, Instant from) {
        return alerts.countAlerts(whose(username, admin), state, from);
    }

    @Override
    public AlertEvents acknowledge(String username, boolean admin, long id) {
        AlertEvents alert = alerts.findAlert(id);
        Users user = user(username);
        if (alert == null || !admin && !user.getId().equals(alert.getUserId())) {
            throw new NotFoundException("Alert not found: " + id);
        }
        if (!ACKNOWLEDGED.equals(alert.getState())) {
            alert.setState(ACKNOWLEDGED);
            alert.setAcknowledgedBy(user.getId());
            alert.setAcknowledgedAt(Instant.now().truncatedTo(ChronoUnit.MILLIS));
            alerts.updateAlert(alert);
        }
        return alert;
    }

    @Override
    public List<AlertEvents> alertsAfter(String username, boolean admin, long id, int limit) {
        return alerts.findAlertsAfter(whose(username, admin), id, limit);
    }

    @Override
    public long lastAlert(String username, boolean admin) {
        return alerts.lastAlertId(whose(username, admin));
    }

    private Long whose(String username, boolean admin) {
        return admin ? null : user(username).getId();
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
