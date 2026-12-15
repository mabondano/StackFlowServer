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
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;

/**
 * {@code V015__workflow.sql} (GSM1.5). Flyway has applied it to {@code stackflowdb_test}, which started empty. The second
 * half checks it on a database that comes from v1, with rows and with the foreign key names that MariaDB chooses: it
 * runs the same file on copies of the v1 tables, whose names start with {@code mig15_}.
 */
@QuarkusTest
class WorkflowMigrationTest {

    private static final String V015 = "db/migration/V015__workflow.sql";
    private static final Path V1_SCRIPT = Path.of("..", "docs", "v1", "sqlscript_stackflowdb.sql");

    /** Tables of v1 that V015 reads or changes, parents first. */
    private static final List<String> V1_TABLES = List.of("users", "projects", "pipelines", "pipeline_steps",
            "pipeline_versions", "pipeline_current_version", "scenarios", "scenario_entities", "scenario_runs");

    /** A name of a table or of a constraint, as a whole word. */
    private static final Pattern NAMES = Pattern.compile("\\b(v1_pipeline\\w*|users|projects|pipelines|pipeline_steps|"
            + "pipeline_versions|pipeline_current_version|scenarios|scenario_entities|scenario_runs|workspaces|use_cases|"
            + "use_case_references|(?:fk|uk)_\\w+)\\b");

    @Inject
    DataSource dataSource;

    /** Everything happens in a transaction that is rolled back: nothing stays in the database. */
    @Test
    void theRulesForDeletingAreInTheDatabase() throws SQLException {
        try (Connection c = dataSource.getConnection(); Statement st = c.createStatement()) {
            c.setAutoCommit(false);
            try {
                checkDeleting(st, "");
            } finally {
                c.rollback();
            }
        }
    }

    @Test
    void aDatabaseOfV1KeepsItsRows() throws Exception {
        try (Connection c = dataSource.getConnection(); Statement st = c.createStatement()) {
            dropCopies(st);
            try {
                for (String table : V1_TABLES) {
                    st.execute(prefixed(createTable(table)));
                }
                st.execute("INSERT INTO mig15_users (id, username, email, password_hash) VALUES (1, 'a', 'a@x', 'x')");
                st.execute("INSERT INTO mig15_pipelines (id, user_id, name, config) VALUES (7, 1, 'old', '{\"k\":3}')");
                st.execute("INSERT INTO mig15_pipeline_steps (pipeline_id, step_order, operation) VALUES (7, 1, 'fft')");
                st.execute("INSERT INTO mig15_pipeline_versions (pipeline_id, version_number, operation, inputs_json, "
                        + "output_data) VALUES (7, 1, 'fft', '[]', 'abc')");
                st.execute("INSERT INTO mig15_pipeline_current_version VALUES (7, 1)");
                st.execute("INSERT INTO mig15_scenarios (id, name, creator_id, config, created_at) VALUES "
                        + "(3, 'calm', 1, '{\"window\":20}', '2025-08-01 10:00:00'), (4, 'empty', 1, NULL, NULL)");
                st.execute("INSERT INTO mig15_scenario_entities (scenario_id, entity_type, entity_id, role) VALUES "
                        + "(3, 'signal', 12, 'input'), (4, 'DATASET', 8, NULL), (3, 'dataset', 9, NULL)");
                st.execute("INSERT INTO mig15_scenario_runs (id, scenario_id, user_id, status, result) VALUES "
                        + "(1, 3, 1, 'success', 'ok'), (2, 3, NULL, NULL, NULL), (3, 4, 1, 'RUNNING', NULL), "
                        + "(4, 4, 1, 'canceled', NULL)");

                for (String statement : statements(read(V015))) {
                    st.execute(prefixed(statement));
                }

                assertEquals("7|1|old|{\"k\":3}", row(st, "SELECT id, user_id, name, config FROM mig15_v1_pipelines"));
                assertEquals("7|1|fft", row(st, "SELECT pipeline_id, step_order, operation FROM mig15_v1_pipeline_steps"));
                assertEquals("7|1|abc", row(st,
                        "SELECT pipeline_id, version_number, output_data FROM mig15_v1_pipeline_versions"));
                assertEquals("7|1", row(st, "SELECT * FROM mig15_v1_pipeline_current_version"));
                assertEquals("0", row(st, "SELECT COUNT(*) FROM mig15_pipelines"));

                assertEquals("calm|1|null|null|{\"window\":20}|1", row(st, "SELECT name, creator_id, project_id, "
                        + "pipeline_version, config, updated_at = created_at FROM mig15_scenarios WHERE id = 3"));
                assertEquals("1", row(st, "SELECT created_at IS NOT NULL FROM mig15_scenarios WHERE id = 4"));
                assertEquals("SIGNAL:12:0,DATASET:9:1", row(st, "SELECT GROUP_CONCAT(entity_type, ':', entity_id, ':', "
                        + "position ORDER BY position) FROM mig15_scenario_entities WHERE scenario_id = 3"));
                assertEquals("COMPLETED,FAILED,FAILED,CANCELLED",
                        row(st, "SELECT GROUP_CONCAT(status ORDER BY id) FROM mig15_scenario_runs"));
                assertEquals("ok", row(st, "SELECT result FROM mig15_scenario_runs WHERE id = 1"));

                checkDeleting(st, "mig15_");
                st.execute("DELETE FROM mig15_users WHERE id = 1");
                assertEquals("1", row(st, "SELECT user_id FROM mig15_v1_pipelines"), "an old pipeline blocks nobody");
                assertEquals("null", row(st, "SELECT creator_id FROM mig15_scenarios WHERE id = 3"));
            } finally {
                dropCopies(st);
            }
        }
    }

    /** DISENO_GSM §9, as far as the database takes care of it. {@code p} is the prefix of the tables. */
    private static void checkDeleting(Statement st, String p) throws SQLException {
        long user = insert(st, "INSERT INTO " + p + "users (username, email, password_hash) "
                + "VALUES ('gsm15', 'gsm15@test.local', 'x')");
        long member = insert(st, "INSERT INTO " + p + "users (username, email, password_hash) "
                + "VALUES ('gsm15-b', 'gsm15-b@test.local', 'x')");
        long project = insert(st, "INSERT INTO " + p + "projects (name, owner_id) VALUES ('gsm15', " + user + ")");
        long pipeline = insert(st, "INSERT INTO " + p + "pipelines (project_id, current_version) VALUES ("
                + project + ", 1)");
        assertThrows(SQLIntegrityConstraintViolationException.class, () -> insert(st, "INSERT INTO " + p
                + "pipelines (project_id, current_version) VALUES (" + project + ", 1)"), "one pipeline per project");
        String version = "INSERT INTO " + p + "pipeline_versions (pipeline_id, version_number, created_by) VALUES ("
                + pipeline + ", 1, " + member + ")";
        long versionId = insert(st, version);
        assertThrows(SQLIntegrityConstraintViolationException.class, () -> insert(st, version), "a number is used once");
        insert(st, "INSERT INTO " + p + "pipeline_steps (version_id, step_order, kind, operation) VALUES ("
                + versionId + ", 0, 'RPN', 'fft')");
        long scenario = insert(st, "INSERT INTO " + p + "scenarios (name, creator_id, project_id, pipeline_version) "
                + "VALUES ('s', " + member + ", " + project + ", 1)");
        insert(st, "INSERT INTO " + p + "scenario_entities (scenario_id, entity_type, entity_id) VALUES ("
                + scenario + ", 'SIGNAL', 12)");
        long run = insert(st, "INSERT INTO " + p + "scenario_runs (scenario_id, user_id, project_id, status) VALUES ("
                + scenario + ", " + member + ", " + project + ", 'RUNNING')");
        st.execute("UPDATE " + p + "scenarios SET golden_run_id = " + run + " WHERE id = " + scenario);
        insert(st, "INSERT INTO " + p + "workspaces (user_id, name, object_type, object_id) VALUES (" + member
                + ", 'w', 'PROJECT', " + project + ")");
        long useCase = insert(st, "INSERT INTO " + p + "use_cases (user_id, name) VALUES (" + member + ", 'u')");
        insert(st, "INSERT INTO " + p + "use_case_references (use_case_id, position, object_type, object_id) VALUES ("
                + useCase + ", 0, 'PROJECT', " + project + ")");

        // A user: personal things go, what belongs to the project stays without creator
        st.execute("DELETE FROM " + p + "users WHERE id = " + member);
        assertEquals("0", row(st, "SELECT COUNT(*) FROM " + p + "workspaces WHERE user_id = " + member));
        assertEquals("0", row(st, "SELECT COUNT(*) FROM " + p + "use_case_references WHERE use_case_id = " + useCase));
        assertEquals("null", row(st, "SELECT created_by FROM " + p + "pipeline_versions WHERE id = " + versionId));
        assertEquals("null|" + project, row(st, "SELECT creator_id, project_id FROM " + p + "scenarios WHERE id = "
                + scenario));
        assertEquals("null", row(st, "SELECT user_id FROM " + p + "scenario_runs WHERE id = " + run));

        // A project: its pipeline goes, the scenario stays with its history
        st.execute("DELETE FROM " + p + "projects WHERE id = " + project);
        assertEquals("0", row(st, "SELECT COUNT(*) FROM " + p + "pipelines WHERE id = " + pipeline));
        assertEquals("0", row(st, "SELECT COUNT(*) FROM " + p + "pipeline_steps WHERE version_id = " + versionId));
        assertEquals("null|" + run, row(st, "SELECT project_id, golden_run_id FROM " + p + "scenarios WHERE id = "
                + scenario));
        assertEquals("" + project, row(st, "SELECT project_id FROM " + p + "scenario_runs WHERE id = " + run));

        // A scenario: its data list and its runs go
        st.execute("DELETE FROM " + p + "scenarios WHERE id = " + scenario);
        assertEquals("0", row(st, "SELECT COUNT(*) FROM " + p + "scenario_entities WHERE scenario_id = " + scenario));
        assertEquals("0", row(st, "SELECT COUNT(*) FROM " + p + "scenario_runs WHERE id = " + run));
        st.execute("DELETE FROM " + p + "users WHERE id = " + user);
    }

    private static long insert(Statement st, String sql) throws SQLException {
        st.executeUpdate(sql, Statement.RETURN_GENERATED_KEYS);
        try (ResultSet keys = st.getGeneratedKeys()) {
            keys.next();
            return keys.getLong(1);
        }
    }

    /** The first row, its columns separated by {@code |}. */
    private static String row(Statement st, String sql) throws SQLException {
        try (ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            List<String> values = new ArrayList<>();
            for (int i = 1; i <= rs.getMetaData().getColumnCount(); i++) {
                values.add(String.valueOf(rs.getString(i)));
            }
            return String.join("|", values);
        }
    }

    /** {@code CREATE TABLE} of the script with which v1 made its database; it gives no names to the foreign keys. */
    private static String createTable(String table) throws IOException {
        Matcher m = Pattern.compile("CREATE TABLE " + table + " \\(.*?\\n\\)", Pattern.DOTALL)
                .matcher(Files.readString(V1_SCRIPT).replace("\r\n", "\n"));
        m.find();
        return m.group();
    }

    private static String prefixed(String sql) {
        return NAMES.matcher(sql).replaceAll("mig15_$1");
    }

    private static String read(String resource) throws IOException {
        try (InputStream in = Thread.currentThread().getContextClassLoader().getResourceAsStream(resource)) {
            assertNotNull(in, resource);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
    }

    private static List<String> statements(String script) {
        List<String> statements = new ArrayList<>();
        for (String part : script.replaceAll("(?m)^--.*$", "").split(";[ ]*\n")) {
            if (!part.isBlank()) {
                statements.add(part.strip());
            }
        }
        return statements;
    }

    private static void dropCopies(Statement st) throws SQLException {
        List<String> tables = new ArrayList<>();
        try (ResultSet rs = st.executeQuery("SELECT table_name FROM information_schema.tables "
                + "WHERE table_schema = DATABASE() AND table_name LIKE 'mig15\\_%'")) {
            while (rs.next()) {
                tables.add(rs.getString(1));
            }
        }
        st.execute("SET FOREIGN_KEY_CHECKS = 0");
        try {
            for (String table : tables) {
                st.execute("DROP TABLE `" + table + "`");
            }
        } finally {
            st.execute("SET FOREIGN_KEY_CHECKS = 1");
        }
    }
}
