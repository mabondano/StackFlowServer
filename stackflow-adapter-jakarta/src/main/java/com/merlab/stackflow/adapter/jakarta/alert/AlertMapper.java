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
package com.merlab.stackflow.adapter.jakarta.alert;

import com.merlab.stackflow.contract.alert.AlertDTO;
import com.merlab.stackflow.contract.alert.AlertRuleDTO;
import com.merlab.stackflow.scenario.AlertRuleContent;
import com.merlab.stackflow.storage.entity.AlertEvents;
import com.merlab.stackflow.storage.entity.AlertRules;

/** Between the DTOs of the alerts and the classes of the server (I3.2). */
public final class AlertMapper {

    private AlertMapper() {
    }

    public static AlertRuleContent toContent(AlertRuleDTO body) {
        return new AlertRuleContent(body.name(), body.streamId(), body.metric(), body.condition(), body.threshold(),
                body.severity(), body.cooldownSecondsOrDefault(), body.active(), body.signal(), body.scenarioId(),
                body.useCaseId());
    }

    public static AlertRuleDTO toDTO(AlertRules rule) {
        return new AlertRuleDTO(rule.getId(), rule.getName(), rule.getStreamId(), rule.getMetric(), rule.getCondition(),
                rule.getThreshold(), rule.getSeverity(), rule.getCooldownSeconds(), rule.isEnabled(),
                rule.getSignal(), rule.getScenarioId(), rule.getUseCaseId());
    }

    public static AlertDTO toDTO(AlertEvents alert) {
        return new AlertDTO(alert.getId(), alert.getRuleId(), alert.getRuleName(), alert.getStreamId(),
                alert.getWindowIndex(), alert.getMetric(), alert.getCondition(), alert.getThreshold(), alert.getValue(),
                alert.getSeverity(), alert.getMessage(), alert.getState(), alert.getTriggeredAt().toString(),
                alert.getAcknowledgedBy(), alert.getAcknowledgedAt() == null ? null : alert.getAcknowledgedAt().toString(),
                alert.getSignal(), alert.getScenarioJobId(), alert.getUseCaseJobId(), alert.getActionError());
    }
}
