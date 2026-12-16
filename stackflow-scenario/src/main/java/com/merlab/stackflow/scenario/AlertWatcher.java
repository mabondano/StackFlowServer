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
import com.merlab.stackflow.pipeline.AlertRuleEvaluator;
import com.merlab.stackflow.pipeline.StreamResult;
import com.merlab.stackflow.pipeline.StreamService;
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

    private final AlertDao alerts;
    private final UserDao users;
    private final StreamService streams;
    private final AlertBus bus;

    @Inject
    public AlertWatcher(AlertDao alerts, UserDao users, StreamService streams, AlertBus bus) {
        this.alerts = alerts;
        this.users = users;
        this.streams = streams;
        this.bus = bus;
    }

    void onResult(@Observes StreamResult result) {
        if (result.errorCode() != null) {
            return;
        }
        try {
            for (AlertRules rule : alerts.findRulesOfStream(result.streamId())) {
                check(rule, result);
            }
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "The alert rules of stream " + result.streamId() + " could not be checked", e);
        }
    }

    private void check(AlertRules rule, StreamResult result) {
        Users user = users.findById(rule.getCreatorId());
        Double previous = AlertRuleEvaluator.RATE.equals(rule.getCondition()) ? AlertRuleEvaluator.value(rule.getMetric(),
                before(result)) : null;
        Double value = AlertRuleEvaluator.crossed(rule.getCondition(), rule.getThreshold(),
                AlertRuleEvaluator.value(rule.getMetric(), result), previous);
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        if (value == null || user == null || !maySee(user, result.streamId())
                || AlertRuleEvaluator.resting(alerts.lastAlert(rule.getId()), rule.getCooldownSeconds(), now)) {
            return;
        }
        AlertEvents alert = new AlertEvents(user.getId(), rule.getId(), rule.getName(), result.streamId(),
                result.windowIndex(), rule.getMetric(), rule.getCondition(), rule.getThreshold(), value, rule.getSeverity(),
                AlertRuleEvaluator.message(rule.getMetric(), rule.getCondition(), rule.getThreshold(), value), now);
        alerts.saveAlert(alert);
        bus.publish();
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
