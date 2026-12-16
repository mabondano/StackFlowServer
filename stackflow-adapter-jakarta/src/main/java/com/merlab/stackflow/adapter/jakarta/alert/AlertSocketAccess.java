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

import com.merlab.stackflow.adapter.jakarta.auth.SocketUsers;
import com.merlab.stackflow.contract.alert.AlertDTO;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.scenario.AlertService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.control.ActivateRequestContext;
import jakarta.inject.Inject;
import java.util.List;

/** Database access for {@link AlertSocketEndpoint}; its threads belong to no HTTP request. */
@ApplicationScoped
@ActivateRequestContext
public class AlertSocketAccess {

    private static final int AT_ONCE = 100;

    private final SocketUsers users;
    private final AlertService alerts;

    @Inject
    public AlertSocketAccess(SocketUsers users, AlertService alerts) {
        this.users = users;
        this.alerts = alerts;
    }

    /** @throws com.merlab.stackflow.domain.error.StackflowException if the user may not see alerts */
    public long last(String username) {
        return alerts.lastAlert(username, users.isAdmin(username, Roles.VIEWER));
    }

    /** Some alerts behind an id, the oldest first. */
    public List<AlertDTO> after(String username, long id) {
        return alerts.alertsAfter(username, users.isAdmin(username, Roles.VIEWER), id, AT_ONCE).stream()
                .map(AlertMapper::toDTO).toList();
    }
}
