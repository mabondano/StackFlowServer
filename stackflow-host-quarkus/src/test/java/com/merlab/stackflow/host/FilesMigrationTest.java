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
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;

/** {@code V004__files.sql} (C1.5): metadata of stored files, the bytes stay on disk. */
@QuarkusTest
class FilesMigrationTest {

    private static final String SHA = "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08";

    @Inject
    DataSource dataSource;

    @Test
    void storedFilesHasTheFieldsOfStoredFile() throws SQLException {
        Map<String, String> columns = new LinkedHashMap<>();
        try (Connection c = dataSource.getConnection();
                PreparedStatement ps = c.prepareStatement("SELECT column_name, column_type FROM "
                        + "information_schema.columns WHERE table_schema = DATABASE() "
                        + "AND table_name = 'stored_files' ORDER BY ordinal_position");
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                columns.put(rs.getString(1), rs.getString(2));
            }
        }
        assertEquals(Map.of("id", "bigint(20)", "file_name", "varchar(255)", "media_type", "varchar(255)",
                "size_bytes", "bigint(20)", "sha256", "char(64)", "origin", "varchar(16)",
                "owner_id", "bigint(20)", "created_at", "datetime"), columns);
    }

    @Test
    void sha256IsIndexedToFindDuplicates() throws SQLException {
        try (Connection c = dataSource.getConnection();
                PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM information_schema.statistics "
                        + "WHERE table_schema = DATABASE() AND table_name = 'stored_files' "
                        + "AND index_name = 'idx_stored_files_sha256' AND column_name = 'sha256'");
                ResultSet rs = ps.executeQuery()) {
            assertTrue(rs.next());
            assertEquals(1, rs.getInt(1));
        }
    }

    /** Inside a transaction that is rolled back: nothing stays in the database. */
    @Test
    void aFileWithoutOwnerIsAllowedButTheOwnerMustExist() throws SQLException {
        try (Connection c = dataSource.getConnection()) {
            c.setAutoCommit(false);
            try {
                insert(c, null);
                assertThrows(SQLIntegrityConstraintViolationException.class, () -> insert(c, 999_999_999L));
            } finally {
                c.rollback();
            }
        }
    }

    private static void insert(Connection c, Long owner) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO stored_files "
                + "(file_name, media_type, size_bytes, sha256, origin, owner_id) "
                + "VALUES ('voice.wav', 'audio/wav', 352844, ?, 'JOB', ?)")) {
            ps.setString(1, SHA);
            if (owner == null) {
                ps.setNull(2, java.sql.Types.BIGINT);
            } else {
                ps.setLong(2, owner);
            }
            ps.executeUpdate();
        }
    }
}
