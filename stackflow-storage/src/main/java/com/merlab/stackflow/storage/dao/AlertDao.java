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
package com.merlab.stackflow.storage.dao;

import com.merlab.stackflow.storage.entity.AlertEvents;
import com.merlab.stackflow.storage.entity.AlertRules;
import java.time.Instant;
import java.util.List;

/** Alert rules and raised alerts (I1.1). */
public interface AlertDao {

    AlertRules findRule(long id);

    /** @param userId who created them; {@code null} for all */
    List<AlertRules> findRules(Long userId);

    /** The enabled rules of a stream. */
    List<AlertRules> findRulesOfStream(long streamId);

    /** The enabled rules for the numbers of the server (K1.4). */
    List<AlertRules> findRulesOfServer();

    void saveRule(AlertRules rule);

    void updateRule(AlertRules rule);

    void deleteRule(AlertRules rule);

    AlertEvents findAlert(long id);

    /**
     * One page, the newest first. Each filter may be {@code null}.
     *
     * @param userId whose rules raised them
     * @param state  {@code OPEN} or {@code ACKNOWLEDGED}
     * @param from   the first moment
     */
    List<AlertEvents> findAlerts(Long userId, String state, Instant from, int offset, int limit);

    /** With the filters of {@link #findAlerts}. */
    long countAlerts(Long userId, String state, Instant from);

    /**
     * What the alert has started; changes nothing else.
     *
     * @param error why something did not start; otherwise {@code null}
     */
    void setActions(long id, String scenarioJobId, String useCaseJobId, String error);

    /** The alerts behind an id, the oldest first. */
    List<AlertEvents> findAlertsAfter(Long userId, long id, int limit);

    /** 0 without any alert. */
    long lastAlertId(Long userId);

    /** When the rule raised its last alert; {@code null} if it never did. */
    Instant lastAlert(long ruleId);

    void saveAlert(AlertEvents alert);

    void updateAlert(AlertEvents alert);
}
