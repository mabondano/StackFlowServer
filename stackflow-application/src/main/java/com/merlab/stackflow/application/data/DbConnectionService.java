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
package com.merlab.stackflow.application.data;

import com.merlab.stackflow.storage.entity.DbConnections;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Connections to external databases (F4.2 to F4.4): MariaDB and PostgreSQL. You see only your connections; an ADMIN
 * sees all. The password is stored encrypted and never given back.
 */
public interface DbConnectionService {

    /** The types of database a connection can reach. */
    List<String> TYPES = List.of("MARIADB", "POSTGRESQL");

    List<DbConnections> list(String username, boolean admin);

    DbConnections get(String username, boolean admin, long id);

    /** @param password may be null: then the connection has none */
    DbConnections create(String username, Settings settings, String password);

    /** @param password null keeps the stored one */
    DbConnections update(String username, boolean admin, long id, Settings settings, String password);

    void delete(String username, boolean admin, long id);

    /** Opens the connection once and closes it: a failure is a result too, never an exception. */
    TestResult test(String username, boolean admin, long id);

    /**
     * Opens a read-only connection without auto-commit, for a query (F4.4). The caller closes it.
     *
     * @throws SQLException if the database cannot be reached; the message never holds the password
     */
    Connection open(String username, boolean admin, long id) throws SQLException;

    /** Everything of a connection except the password. */
    record Settings(String name, String type, String host, int port, String database, String user) {
    }

    /** What a test found. */
    record TestResult(boolean success, String message, Long latencyMs, String serverVersion) {
    }
}
