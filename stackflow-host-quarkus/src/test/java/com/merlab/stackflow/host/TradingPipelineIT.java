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
import org.junit.jupiter.api.Test;

/** Trading from end to end (U2.3, U2.4) with the invented candles of {@code docs/v2/examples}; it sends no orders. */
class TradingPipelineIT extends AbstractExampleIT {

    private static final String DATASETS = ApiPaths.API_BASE + ApiPaths.Datasets.RESOURCE;
    private static final String SCENARIOS = ApiPaths.API_BASE + ApiPaths.Scenarios.RESOURCE;
    private static final String CONFIG = "{\"window\":5,\"horizon\":5}";

    /** Calculated apart from MerLabCore: the mean of 5 prices, and ARIMA(1,1,0) by least squares. */
    private static final double[] FORECAST = {1.0891344291541258, 1.089241962183017, 1.0893324192007359,
        1.0894089219492171, 1.0894740214707974};

    @Test
    void candlesBecomeAForecast() throws Exception {
        long file = upload("eurusd-h1.csv", "text/csv");
        long candles = 0;
        long close = 0;
        long project = 0;
        long scenario = 0;
        try {
            JsonNode table = read(201, sendJson("POST", DATASETS + ApiPaths.Datasets.IMPORT,
                    "{\"fileId\":\"" + file + "\",\"format\":\"OHLCV_CSV\",\"options\":{\"name\":\"it-candles\"}}"));
            candles = table.get("id").asLong();
            assertEquals(240, table.get("rows").asInt());
            JsonNode prices = read(201, sendJson("POST", SIGNALS + ApiPaths.Signals.IMPORT, "{\"fileId\":\"" + file
                    + "\",\"format\":\"CSV\",\"options\":{\"name\":\"it-close\",\"columns\":[\"close\"]}}"));
            close = prices.get("id").asLong();
            assertEquals(240, prices.get("length").asInt());

            project = read(201, sendJson("POST", PROJECTS, "{\"name\":\"it-trading\"}")).get("id").asLong();
            assertForecast(run(project, "trading-ma-ml.json", close, CONFIG));

            scenario = read(201, sendJson("POST", SCENARIOS, "{\"name\":\"it-trading\",\"projectId\":" + project
                    + ",\"data\":[{\"ref\":\"signal:" + close + "\",\"role\":\"input\"}],\"config\":" + CONFIG + "}"))
                    .get("id").asLong();
            theReferenceStaysTheSame(scenario);
        } finally {
            delete(SCENARIOS, scenario);
            delete(PROJECTS, project);
            delete(SIGNALS, close);
            delete(DATASETS, candles);
            delete(FILES, file);
        }
    }

    private static void assertForecast(JsonNode result) {
        JsonNode forecast = result.get("outputs").get(0).get("value");
        assertEquals(FORECAST.length, forecast.size());
        for (int i = 0; i < FORECAST.length; i++) {
            assertEquals(FORECAST[i], forecast.get(i).asDouble(), 1e-12);
        }
    }

    /** One run becomes the reference, and the regression calculates it again (U2.4). */
    private static void theReferenceStaysTheSame(long scenario) throws Exception {
        String path = SCENARIOS + "/" + scenario;
        result(read(202, sendJson("POST", path + "/runs", "{}")).get("jobId").asText());
        long golden = read(200, get(path + "/runs")).get("items").get(0).get("id").asLong();
        read(200, sendJson("PUT", path + "/golden", "{\"runId\":" + golden + "}"));

        JsonNode batch = read(202, sendJson("POST", SCENARIOS + "/golden/runs", "{\"tolerance\":0}"));
        assertTrue(batch.get("accepted").toString().matches(".*\\b" + scenario + "\\b.*"), batch.toString());
        result(batch.get("job").get("jobId").asText()); // the account of the IT may have other references, too
        JsonNode runs = read(200, get(path + "/runs"));
        assertEquals(2, runs.get("total").asInt());
        long again = runs.get("items").get(0).get("id").asLong();
        assertTrue(read(200, get(path + "/runs/" + again + "/compare/" + golden)).get("equal").asBoolean());
    }
}
