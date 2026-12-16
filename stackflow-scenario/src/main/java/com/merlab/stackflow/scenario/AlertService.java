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

import com.merlab.stackflow.storage.entity.AlertEvents;
import com.merlab.stackflow.storage.entity.AlertRules;
import java.time.Instant;
import java.util.List;

/**
 * Alert rules and the alerts they raise (I3.2, DA-020). Everybody has the own rules and their alerts; an ADMIN sees and
 * changes all.
 *
 * <p>In every method {@code username} is the logged-in user and {@code admin} tells whether the user has the role ADMIN.
 * All with an id throw {@link com.merlab.stackflow.domain.error.NotFoundException} (404) if there is none for the user.</p>
 */
public interface AlertService {

    /** Ordered by id. */
    List<AlertRules> rules(String username, boolean admin);

    AlertRules rule(String username, boolean admin, long id);

    /**
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) if the user sees no such stream, scenario or
     *         use case
     */
    AlertRules createRule(String username, boolean admin, AlertRuleContent content);

    /**
     * Replaces everything; the alerts it has raised stay as they are.
     *
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) if the user sees no such stream, scenario or
     *         use case
     */
    AlertRules updateRule(String username, boolean admin, long id, AlertRuleContent content);

    /** Its alerts stay. */
    void deleteRule(String username, boolean admin, long id);

    /**
     * One page, the newest first.
     *
     * @param state {@code OPEN}, {@code ACKNOWLEDGED} or {@code null} for both
     * @param from  the first moment; {@code null} for all
     */
    List<AlertEvents> alerts(String username, boolean admin, String state, Instant from, int offset, int limit);

    long countAlerts(String username, boolean admin, String state, Instant from);

    /** Somebody has seen it; a second time changes nothing. */
    AlertEvents acknowledge(String username, boolean admin, long id);

    /** The alerts behind an id, the oldest first. */
    List<AlertEvents> alertsAfter(String username, boolean admin, long id, int limit);

    /** The id of the last alert; 0 without one. */
    long lastAlert(String username, boolean admin);
}
