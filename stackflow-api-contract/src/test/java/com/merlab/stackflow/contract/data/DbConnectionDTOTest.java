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

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.mapper;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link DbConnectionDTO}, {@link DbConnectionTestDTO} and {@link DataImportQueryDTO}. */
class DbConnectionDTOTest {

    private static final String SECRET = "s3cret-Passw0rd";

    private static DbConnectionDTO request() {
        return new DbConnectionDTO(null, "broker history", "POSTGRESQL", "db.local", 5432, "ticks", "reader", SECRET,
                null, null);
    }

    private static DbConnectionDTO stored() {
        return new DbConnectionDTO(2L, "broker history", "POSTGRESQL", "db.local", 5432, "ticks", "reader", SECRET,
                null, "2026-12-05T12:00:00Z");
    }

    @Test
    void requestCarriesThePassword() {
        DbConnectionDTO read = fromJson("{\"name\":\"broker history\",\"type\":\"POSTGRESQL\",\"host\":\"db.local\","
                + "\"port\":5432,\"database\":\"ticks\",\"user\":\"reader\",\"password\":\"" + SECRET + "\"}",
                DbConnectionDTO.class);
        assertEquals(request(), read);
        assertValid(read);
    }

    @Test
    void passwordIsNeverInTheResponse() {
        DbConnectionDTO response = stored().withoutPassword(true);
        assertNull(response.password());
        assertTrue(response.passwordSet());
        String json = toJson(response);
        assertEquals("{\"id\":2,\"name\":\"broker history\",\"type\":\"POSTGRESQL\",\"host\":\"db.local\",\"port\":5432,"
                + "\"database\":\"ticks\",\"user\":\"reader\",\"passwordSet\":true,\"createdAt\":\"2026-12-05T12:00:00Z\"}",
                json);
        assertFalse(json.contains(SECRET));
    }

    @Test
    void passwordIsAbsentEvenWithAMapperThatWritesNulls() throws Exception {
        ObjectMapper writesNulls = mapper().copy().setSerializationInclusion(JsonInclude.Include.ALWAYS);
        String json = writesNulls.writeValueAsString(stored().withoutPassword(false));
        assertTrue(json.contains("\"password\":null"));
        assertTrue(json.contains("\"passwordSet\":false"));
        assertFalse(json.contains(SECRET));
    }

    @Test
    void toStringHidesThePassword() {
        assertFalse(stored().toString().contains(SECRET));
        assertTrue(stored().toString().contains("password=***"));
    }

    @Test
    void connectionFieldsAreChecked() {
        assertEquals(Set.of("id", "name", "type", "host", "port", "database", "user"),
                violatedFields(new DbConnectionDTO(0L, "", "ORACLE", " ", null, "", null, null, null, null)));
        assertEquals(Set.of("port"), violatedFields(new DbConnectionDTO(null, "n", "MARIADB", "h", 65_536, "d", "u",
                null, null, null)));
        assertValid(new DbConnectionDTO(null, "n", "MARIADB", "localhost", 3307, "stackflowdb", "stackflow", null,
                null, null));
    }

    @Test
    void connectionTestRoundTrips() {
        DbConnectionTestDTO ok = new DbConnectionTestDTO(true, "connected", 18L, "PostgreSQL 16.4");
        assertEquals(ok, fromJson("{\"success\":true,\"message\":\"connected\",\"latencyMs\":18,"
                + "\"serverVersion\":\"PostgreSQL 16.4\"}", DbConnectionTestDTO.class));
        DbConnectionTestDTO failed = new DbConnectionTestDTO(false, "connection refused", null, null);
        assertEquals(failed, roundTrip(failed, DbConnectionTestDTO.class));
        assertValid(failed);
        assertEquals(Set.of("message", "latencyMs"), violatedFields(new DbConnectionTestDTO(false, "", -1L, null)));
    }

    @Test
    void importAcceptsReadingQueries() {
        for (String query : new String[] {"SELECT time, bid FROM ticks", "select * from t", "  \n  SELECT 1",
                "WITH last AS (SELECT * FROM ticks) SELECT * FROM last", "Select\n*\nfrom t"}) {
            assertValid(new DataImportQueryDTO(query, "d", null));
        }
        DataImportQueryDTO imp = new DataImportQueryDTO("SELECT 1", "EURUSD ticks", 500_000);
        assertEquals(imp, roundTrip(imp, DataImportQueryDTO.class));
        assertEquals(500_000, imp.maxRowsOrDefault());
        assertEquals(DataImportQueryDTO.DEFAULT_MAX_ROWS, new DataImportQueryDTO("SELECT 1", "d", null).maxRowsOrDefault());
    }

    @Test
    void importRejectsWritingQueriesAndBadLimits() {
        for (String query : new String[] {"DELETE FROM ticks", "DROP TABLE ticks", "UPDATE t SET a = 1",
                "INSERT INTO t VALUES (1)", "selector", "", "-- SELECT\nDELETE FROM t"}) {
            assertEquals(Set.of("query"), violatedFields(new DataImportQueryDTO(query, "d", null)), query);
        }
        assertEquals(Set.of("datasetName", "maxRows"), violatedFields(new DataImportQueryDTO("SELECT 1", "", 0)));
        assertEquals(Set.of("maxRows"),
                violatedFields(new DataImportQueryDTO("SELECT 1", "d", DataImportQueryDTO.MAX_ROWS + 1)));
    }

    @Test
    void patternIsOnlyAFirstFilter() {
        // A second statement after a SELECT passes the pattern: the server's read-only transaction stops it.
        assertValid(new DataImportQueryDTO("SELECT 1; DELETE FROM ticks", "d", null));
    }
}
