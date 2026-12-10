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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;

/** {@code V002__jobs.sql} (C1.3): {@code job_queue} as in the ER (UUID id) and the new {@code job_events}. */
@QuarkusTest
class JobsMigrationTest {

    @Inject
    DataSource dataSource;

    @Test
    void jobEventsHasTheColumnsOfTheEr() throws SQLException {
        Map<String, String> columns = describe("job_events");
        assertEquals(Map.of("id", "bigint(20)", "job_id", "varchar(36)", "seq", "bigint(20)", "ts", "datetime",
                "node", "varchar(128)", "status", "varchar(32)", "message", "varchar(2048)"), columns);
    }

    @Test
    void jobQueueHasTheColumnsOfTheErPlusTheKeptV1Ones() throws SQLException {
        Map<String, String> columns = describe("job_queue");
        assertEquals("varchar(36)", columns.get("id"));
        for (String column : new String[] {"type", "status", "payload_json", "result_json", "error_code",
            "error_message", "engine_run_id", "correlation_id", "created_by", "created_at", "started_at",
            "finished_at", "version", "event_seq", "entity_type", "entity_id", "priority"}) {
            assertTrue(columns.containsKey(column), "job_queue." + column + " in " + columns.keySet());
        }
        assertTrue(!columns.containsKey("user_id") && !columns.containsKey("payload"),
                "v1 user_id and payload are now created_by and payload_json");
    }

    @Test
    void tablesThatPointToJobsUseTheUuid() throws SQLException {
        assertEquals("varchar(36)", describe("post_process_tasks").get("job_id"));
        assertEquals("varchar(36)", describe("schedules").get("job_id"));
    }

    /** V011 (D6.2). */
    @Test
    void schedulesKnowWhatTheyStart() throws SQLException {
        Map<String, String> columns = describe("schedules");
        assertEquals("varchar(32)", columns.get("job_type"));
        assertEquals("longtext", columns.get("payload_json"));
    }

    /** V010 (D6.1). */
    @Test
    void followUpsKnowTheirTriggerAndTheirJob() throws SQLException {
        Map<String, String> columns = describe("post_process_tasks");
        assertEquals("varchar(16)", columns.get("on_status"));
        assertEquals("varchar(36)", columns.get("started_job_id"));
    }

    /** Inside a transaction that is rolled back: nothing stays in the test database. */
    @Test
    void eventSequenceIsUniquePerJob() throws SQLException {
        try (Connection c = dataSource.getConnection()) {
            c.setAutoCommit(false);
            try {
                String job = UUID.randomUUID().toString();
                update(c, "INSERT INTO job_queue (id, type, status) VALUES (?, 'TEST_ECHO', 'PENDING')", job);
                update(c, "INSERT INTO job_events (job_id, seq, ts, status) VALUES (?, 1, NOW(), 'PENDING')", job);
                update(c, "INSERT INTO job_events (job_id, seq, ts, status) VALUES (?, 2, NOW(), 'RUNNING')", job);
                assertThrows(SQLIntegrityConstraintViolationException.class, () -> update(c,
                        "INSERT INTO job_events (job_id, seq, ts, status) VALUES (?, 2, NOW(), 'RUNNING')", job));
                assertThrows(SQLIntegrityConstraintViolationException.class, () -> update(c,
                        "INSERT INTO job_events (job_id, seq, ts, status) VALUES (?, 1, NOW(), 'PENDING')",
                        UUID.randomUUID().toString()), "an event needs an existing job");
            } finally {
                c.rollback();
            }
        }
    }

    private Map<String, String> describe(String table) throws SQLException {
        Map<String, String> columns = new LinkedHashMap<>();
        try (Connection c = dataSource.getConnection();
                PreparedStatement ps = c.prepareStatement("SELECT column_name, column_type FROM "
                        + "information_schema.columns WHERE table_schema = DATABASE() AND table_name = ? "
                        + "ORDER BY ordinal_position")) {
            ps.setString(1, table);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    columns.put(rs.getString(1), rs.getString(2));
                }
            }
        }
        return columns;
    }

    private static void update(Connection c, String sql, String jobId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, jobId);
            ps.executeUpdate();
        }
    }
}
