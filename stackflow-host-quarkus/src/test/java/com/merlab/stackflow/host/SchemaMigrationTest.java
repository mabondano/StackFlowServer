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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;

/**
 * Flyway migrations at start (C1.1, C1.2): after the test application starts, {@code stackflowdb_test} has the
 * schema of {@code V001__baseline.sql}. The expected tables and foreign keys are read from the migration itself
 * (in the {@code stackflow-storage} jar), so test and migration cannot drift apart.
 */
@QuarkusTest
class SchemaMigrationTest {

    private static final String V001 = "db/migration/V001__baseline.sql";

    @Inject
    DataSource dataSource;

    @Test
    void baselineIsApplied() throws SQLException {
        Set<String> rows = new LinkedHashSet<>();
        try (Connection c = dataSource.getConnection();
                PreparedStatement ps = c.prepareStatement(
                        "SELECT version, script, type, success FROM flyway_schema_history ORDER BY installed_rank");
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(rs.getString(1) + "|" + rs.getString(2) + "|" + rs.getString(3) + "|" + rs.getBoolean(4));
            }
        }
        assertTrue(rows.contains("001|" + V001 + "|SQL|true"), "Flyway history: " + rows);
    }

    @Test
    void allTwentySevenV1TablesExistAsInnoDbUtf8mb4() throws Exception {
        Set<String> expected = names("CREATE TABLE (\\w+)");
        assertEquals(27, expected.size(), "V001 has the 27 tables of v1");
        // V015 (GSM1.5) keeps the pipelines of v1 under another name; three of the names are in use again
        expected.remove("pipeline_current_version");
        expected.addAll(Set.of("v1_pipelines", "v1_pipeline_steps", "v1_pipeline_versions",
                "v1_pipeline_current_version"));

        Set<String> found = new TreeSet<>();
        try (Connection c = dataSource.getConnection();
                PreparedStatement ps = c.prepareStatement(
                        "SELECT table_name, engine, table_collation FROM information_schema.tables "
                                + "WHERE table_schema = DATABASE()");
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String table = rs.getString(1);
                if (expected.contains(table)) {
                    found.add(table);
                    assertEquals("InnoDB", rs.getString(2), "engine of " + table);
                    assertEquals("utf8mb4_unicode_ci", rs.getString(3), "collation of " + table);
                }
            }
        }
        assertEquals(new TreeSet<>(expected), found);
    }

    @Test
    void allForeignKeysOfV001Exist() throws Exception {
        Set<String> expected = names("CONSTRAINT (fk_\\w+) FOREIGN KEY");
        assertEquals(29, expected.size(), "V001 has the 29 foreign keys of v1");
        // V002 (C1.3) recreates job_queue: its creator column is created_by now (fk_job_queue_created_by)
        expected.remove("fk_job_queue_user_id");
        // V015 (GSM1.5): the pipelines of v1 no longer depend on their user
        expected.remove("fk_pipelines_user_id");

        Set<String> found = new TreeSet<>();
        try (Connection c = dataSource.getConnection();
                PreparedStatement ps = c.prepareStatement(
                        "SELECT constraint_name FROM information_schema.referential_constraints "
                                + "WHERE constraint_schema = DATABASE()");
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                found.add(rs.getString(1));
            }
        }
        assertTrue(found.containsAll(expected), "missing: " + difference(expected, found));
    }

    /** Names captured by group 1 of the pattern in V001, in order. */
    private static Set<String> names(String regex) throws IOException {
        String sql;
        try (InputStream in = Thread.currentThread().getContextClassLoader().getResourceAsStream(V001)) {
            assertNotNull(in, V001 + " is on the classpath (stackflow-storage)");
            sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        Set<String> names = new LinkedHashSet<>();
        Matcher m = Pattern.compile(regex).matcher(sql);
        while (m.find()) {
            names.add(m.group(1));
        }
        return names;
    }

    private static Set<String> difference(Set<String> a, Set<String> b) {
        Set<String> d = new TreeSet<>(a);
        d.removeAll(b);
        return d;
    }
}
