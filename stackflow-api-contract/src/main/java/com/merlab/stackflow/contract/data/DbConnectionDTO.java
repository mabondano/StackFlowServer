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
package com.merlab.stackflow.contract.data;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * A connection to an external database ({@code /db-connections}, table {@code db_connections}; DBAdapter v1),
 * used to import query results as datasets.
 *
 * <p><b>The password is write-only.</b> A client sends it in {@code POST} and {@code PUT}; the server stores it
 * encrypted and never returns it: responses are built with {@link #withoutPassword(boolean)}, which drops it
 * and only says whether one is stored ({@code passwordSet}). In a {@code PUT}, a missing password keeps the
 * stored one. {@link #toString()} hides it as well.</p>
 *
 * <p>Example response: {@code {"id":2,"name":"broker history","type":"POSTGRESQL","host":"db.local","port":5432,
 * "database":"ticks","user":"reader","passwordSet":true,"createdAt":"2026-12-05T12:00:00Z"}}</p>
 *
 * @param id          connection id; {@code null} in a request
 * @param name        connection name, at most 150 characters
 * @param type        {@code MARIADB} or {@code POSTGRESQL}
 * @param host        host name or address, at most 255 characters
 * @param port        TCP port, 1 to 65535
 * @param database    database name, at most 150 characters
 * @param user        database user, at most 100 characters
 * @param password    database password; only in requests, never in responses
 * @param passwordSet whether a password is stored; only in responses
 * @param createdAt   creation time, ISO-8601 text; only in responses
 */
public record DbConnectionDTO(
        @Positive Long id,
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Pattern(regexp = "MARIADB|POSTGRESQL") String type,
        @NotBlank @Size(max = 255) String host,
        @NotNull @Min(1) @Max(65_535) Integer port,
        @NotBlank @Size(max = 150) String database,
        @NotBlank @Size(max = 100) String user,
        @Size(max = 255) String password,
        Boolean passwordSet,
        String createdAt) {

    /** A copy for a response: no password, only whether one is stored. */
    public DbConnectionDTO withoutPassword(boolean stored) {
        return new DbConnectionDTO(id, name, type, host, port, database, user, null, stored, createdAt);
    }

    @Override
    public String toString() {
        return "DbConnectionDTO[id=" + id + ", name=" + name + ", type=" + type + ", host=" + host + ", port=" + port
                + ", database=" + database + ", user=" + user + ", password=" + (password == null ? "null" : "***")
                + ", passwordSet=" + passwordSet + ", createdAt=" + createdAt + "]";
    }
}
