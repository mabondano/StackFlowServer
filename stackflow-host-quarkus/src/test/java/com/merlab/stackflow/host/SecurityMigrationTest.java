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

import com.merlab.stackflow.contract.auth.Roles;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;

/** {@code V003__security.sql} (C1.4): the four roles of Annex A.5 and the {@code api_keys} table. */
@QuarkusTest
class SecurityMigrationTest {

    private static final String HASH_A = "a".repeat(64);

    @Inject
    DataSource dataSource;

    @Test
    void theFourRolesExist() throws SQLException {
        Set<String> roles = new TreeSet<>();
        try (Connection c = dataSource.getConnection();
                Statement st = c.createStatement();
                ResultSet rs = st.executeQuery("SELECT name FROM roles")) {
            while (rs.next()) {
                roles.add(rs.getString(1));
            }
        }
        System.out.println("roles in " + databaseName() + ": " + roles);
        assertTrue(roles.containsAll(Set.of(Roles.VIEWER, Roles.ANALYST, Roles.AUDITOR, Roles.ADMIN)),
                "roles: " + roles);
    }

    @Test
    void apiKeysHasTheColumnsOfTheContract() throws SQLException {
        Map<String, String> columns = new LinkedHashMap<>();
        try (Connection c = dataSource.getConnection();
                PreparedStatement ps = c.prepareStatement("SELECT column_name, column_type FROM "
                        + "information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'api_keys' "
                        + "ORDER BY ordinal_position");
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                columns.put(rs.getString(1), rs.getString(2));
            }
        }
        assertEquals(Map.of("id", "bigint(20)", "user_id", "bigint(20)", "name", "varchar(100)",
                "prefix", "varchar(16)", "key_hash", "char(64)", "created_at", "datetime",
                "expires_at", "datetime", "last_used_at", "datetime"), columns);
    }

    /** Inside a transaction that is rolled back: nothing stays in the database. */
    @Test
    void keyHashIsUniqueAndAKeyBelongsToAUser() throws SQLException {
        try (Connection c = dataSource.getConnection()) {
            c.setAutoCommit(false);
            try {
                long user;
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO users (username, email, password_hash) VALUES ('c14-test', 'c14@test.local', 'x')",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        user = keys.getLong(1);
                    }
                }
                insertKey(c, user, HASH_A);
                assertThrows(SQLIntegrityConstraintViolationException.class, () -> insertKey(c, user, HASH_A),
                        "the same hash twice");
                assertThrows(SQLIntegrityConstraintViolationException.class,
                        () -> insertKey(c, user + 1_000_000, "b".repeat(64)), "a key needs an existing user");
            } finally {
                c.rollback();
            }
        }
    }

    private static void insertKey(Connection c, long user, String hash) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO api_keys (user_id, name, prefix, key_hash) VALUES (?, 'trading-bot', 'sfk_3f9a', ?)")) {
            ps.setLong(1, user);
            ps.setString(2, hash);
            ps.executeUpdate();
        }
    }

    private String databaseName() throws SQLException {
        try (Connection c = dataSource.getConnection()) {
            return c.getCatalog();
        }
    }
}
