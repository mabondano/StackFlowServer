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
package com.merlab.stackflow.host;

import com.merlab.stackflow.scenario.AlertWatcher;
import io.quarkus.scheduler.Scheduled;
import io.quarkus.scheduler.Scheduled.ConcurrentExecution;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/** Looks at the alert rules of the server again and again (K1.4). */
@ApplicationScoped
public class ServerAlertTimer {

    private final AlertWatcher alerts;

    @Inject
    public ServerAlertTimer(AlertWatcher alerts) {
        this.alerts = alerts;
    }

    @Scheduled(every = "{stackflow.monitor.alertEvery}", identity = "server-alerts",
            concurrentExecution = ConcurrentExecution.SKIP)
    void look() {
        alerts.checkServer();
    }
}
