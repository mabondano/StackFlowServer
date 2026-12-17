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
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.data.DataExamples;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** Files, signals, groups, datasets and connections as a black box against the running server (M1.1). */
class DataIT extends AbstractExampleIT {

    private static final String DATASETS = ApiPaths.API_BASE + ApiPaths.Datasets.RESOURCE;
    private static final String GROUPS = ApiPaths.API_BASE + ApiPaths.SignalGroups.RESOURCE;
    private static final String CONNECTIONS = ApiPaths.API_BASE + ApiPaths.DbConnections.RESOURCE;
    private static final String CSV = "close,volume\n1.5,10\n2.5,20\n";

    private static boolean has(JsonNode list, long id) {
        for (JsonNode one : list) {
            if (one.get("id").asLong() == id) {
                return true;
            }
        }
        return false;
    }

    @Test
    void aFileBecomesASignalInAGroup() throws Exception {
        long file = upload("it-prices.csv", "text/csv", CSV.getBytes(StandardCharsets.UTF_8));
        long signal = 0;
        long empty = 0;
        long group = 0;
        try {
            assertEquals("it-prices.csv", read(200, get(FILES + "/" + file)).get("fileName").asText());
            assertEquals(CSV, get(FILES + "/" + file + "/content").body());
            assertTrue(has(read(200, get(FILES)), file));

            signal = read(201, sendJson("POST", SIGNALS + "/import", "{\"fileId\":\"" + file
                    + "\",\"format\":\"CSV\",\"options\":{\"columns\":[\"close\"]}}")).get("id").asLong();
            assertEquals("[1.5,2.5]", read(200, get(SIGNALS + "/" + signal + "/data")).get("values").toString());
            empty = read(201, sendJson("POST", SIGNALS, DataExamples.SIGNAL_CREATE)).get("id").asLong();
            assertEquals("voice filtered", read(200, sendJson("PUT", SIGNALS + "/" + empty, DataExamples.SIGNAL_UPDATE))
                    .get("name").asText());
            assertTrue(has(read(200, get(SIGNALS)), empty));

            group = read(201, sendJson("POST", GROUPS, DataExamples.GROUP_CREATE)).get("id").asLong();
            String path = GROUPS + "/" + group;
            assertEquals(200, send("PUT", path + "/signals/" + signal).statusCode());
            assertEquals("[" + signal + "]", read(200, get(path)).get("signalIds").toString());
            assertEquals(200, send("DELETE", path + "/signals/" + signal).statusCode());
            read(200, sendJson("PUT", path, DataExamples.GROUP_CREATE));
            assertTrue(has(read(200, get(GROUPS)), group));
        } finally {
            delete(GROUPS, group);
            delete(SIGNALS, signal);
            delete(SIGNALS, empty);
            delete(FILES, file);
        }
    }

    @Test
    void aFileBecomesADataset() throws Exception {
        long file = upload("it-prices.csv", "text/csv", CSV.getBytes(StandardCharsets.UTF_8));
        long dataset = 0;
        try {
            dataset = read(201, sendJson("POST", DATASETS + "/import", "{\"fileId\":\"" + file
                    + "\",\"format\":\"CSV\",\"options\":{}}")).get("id").asLong();
            String path = DATASETS + "/" + dataset;
            assertEquals(2, read(200, get(path)).get("rows").asInt());
            assertEquals("[[1.5,10.0],[2.5,20.0]]", read(200, get(path + "/data")).get("rows").toString());
            assertEquals(200, get(path + "/export?format=CSV").statusCode());
            assertEquals("EURUSD H1 2026", read(200, sendJson("PUT", path,
                    DataExamples.DATASET_RENAME)).get("name").asText());
            assertTrue(has(read(200, get(DATASETS)), dataset));
        } finally {
            delete(DATASETS, dataset);
            delete(FILES, file);
        }
    }

    /** With the database of the server itself; its password is read from the local configuration and never shown. */
    @Test
    void aQueryBecomesADataset() throws Exception {
        String body = connection("it-database");
        long connection = read(201, sendJson("POST", CONNECTIONS, body)).get("id").asLong();
        long dataset = 0;
        try {
            String path = CONNECTIONS + "/" + connection;
            assertTrue(has(read(200, get(CONNECTIONS)), connection));
            read(200, get(path));
            read(200, sendJson("PUT", path, connection("it-database renamed")));
            assertTrue(read(200, send("POST", path + "/test")).get("success").asBoolean(), "the database does not answer");
            dataset = result(read(202, sendJson("POST", path + "/import",
                    "{\"query\":\"SELECT 1 AS a, 2.5 AS b UNION SELECT 3, 4.5\",\"datasetName\":\"it-query\"}")).get("jobId")
                            .asText()).get("id").asLong();
            assertEquals(2, read(200, get(DATASETS + "/" + dataset)).get("rows").asInt());
        } finally {
            delete(DATASETS, dataset);
            delete(CONNECTIONS, connection);
        }
    }

    private static String connection(String name) throws Exception {
        return JSON.writeValueAsString(JSON.createObjectNode().put("name", name).put("type", "MARIADB")
                .put("host", "localhost").put("port", Integer.parseInt(localConfig().getProperty("stackflow.db.port",
                        "3307"))).put("database", "stackflowdb")
                .put("user", localConfig().getProperty("stackflow.db.user")).put("password",
                        localConfig().getProperty("stackflow.db.password")));
    }
}
