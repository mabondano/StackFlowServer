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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.storage.dao.AlertDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.AlertEvents;
import com.merlab.stackflow.storage.entity.AlertRules;
import com.merlab.stackflow.storage.entity.Roles;
import com.merlab.stackflow.storage.entity.Users;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** {@link AlertWatcher#checkServer()} (K1.4): memory, failures and queues. */
@ExtendWith(MockitoExtension.class)
class ServerAlertsTest {

    @Mock
    AlertDao alerts;
    @Mock
    UserDao users;
    @Mock
    AlertBus bus;

    private final Map<String, Double> now = new HashMap<>();
    private final List<AlertEvents> raised = new ArrayList<>();
    private AlertWatcher watcher;

    @BeforeEach
    void listen() {
        watcher = new AlertWatcher(alerts, users, null, bus, null, null, null, () -> Map.copyOf(now));
        lenient().doAnswer(call -> raised.add(call.getArgument(0))).when(alerts).saveAlert(any());
        creator("ADMIN");
    }

    private void creator(String role) {
        Users user = mock(Users.class);
        Roles roles = mock(Roles.class);
        lenient().when(roles.getName()).thenReturn(role);
        lenient().when(user.getRolesList()).thenReturn(List.of(roles));
        lenient().when(user.getId()).thenReturn(1L);
        lenient().when(users.findById(1L)).thenReturn(user);
    }

    private void rule(String metric, String condition, double threshold) {
        AlertRules rule = mock(AlertRules.class);
        lenient().when(rule.getId()).thenReturn(5L);
        lenient().when(rule.getStreamId()).thenReturn(null);
        lenient().when(rule.getCreatorId()).thenReturn(1L);
        lenient().when(rule.getMetric()).thenReturn(metric);
        lenient().when(rule.getCondition()).thenReturn(condition);
        lenient().when(rule.getThreshold()).thenReturn(threshold);
        lenient().when(rule.getCooldownSeconds()).thenReturn(60);
        when(alerts.findRulesOfServer()).thenReturn(List.of(rule));
    }

    private int look(double value) {
        now.put("jobs.failed.total", value);
        watcher.checkServer();
        return raised.size();
    }

    @Test
    void aValueAboveTheThresholdRaisesAnAlertWithoutAStream() {
        rule("jobs.failed.total", "GT", 2);
        assertEquals(0, look(2));
        assertEquals(1, look(3));
        assertNull(raised.get(0).getStreamId());
        assertNull(raised.get(0).getWindowIndex());
        assertEquals("jobs.failed.total 3.0 > 2.0", raised.get(0).getMessage());
    }

    @Test
    void aChangeNeedsTwoLooks() {
        rule("jobs.failed.total", "RATE", 0);
        assertEquals(0, look(7));
        assertEquals(0, look(7));
        assertEquals(1, look(8));
    }

    @Test
    void theRuleRests() {
        rule("jobs.failed.total", "GT", 0);
        when(alerts.lastAlert(5L)).thenReturn(Instant.now());
        assertEquals(0, look(1));
    }

    @Test
    void whoIsNoAdminAnyMoreGetsNothing() {
        creator("ANALYST");
        rule("jobs.failed.total", "GT", 0);
        assertEquals(0, look(1));
    }

    @Test
    void aMissingNumberIsNoAlert() {
        rule("jobs.pending", "LT", 5);
        assertEquals(0, look(1));
    }
}
