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
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.contract.common.ApiPaths;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/** The demos of MerLabCore on the running server (E4.5). */
class DemosIT extends AbstractStackflowIT {

    private static final String EXAMPLES = ApiPaths.API_BASE + ApiPaths.Ml.RESOURCE + ApiPaths.Ml.EXAMPLES;
    private static final String JOBS = ApiPaths.API_BASE + ApiPaths.Jobs.RESOURCE + "/";
    private static final ObjectMapper JSON = new ObjectMapper();

    /**
     * They need what no server has: a connection written in the code of MerLabCore, a data server on port 4567, or the
     * DLL of llama.cpp (E32.2, E32.3).
     */
    private static final Set<String> FAIL = Set.of("DataSetPersistence", "RealDataHTTP", "TestDLL");

    /** They need the database of MerLabCore: {@code config/local-db.properties} where the server runs (E32.3). */
    private static final Set<String> DATABASE = Set.of("BasicNN", "BasicNN2", "BasicNN3", "BasicNN4", "RealData",
            "RealDataDBFactory", "RealDataFactory", "RealDataFromDB", "RealDataJSON", "DataSetPersistence2");

    /** The result of the job of a demo, when it is finished. */
    private static JsonNode run(String key) throws Exception {
        HttpResponse<String> started = sendJson("POST", EXAMPLES + "/" + key + "/runs", "");
        assertEquals(202, started.statusCode(), started.body());
        String job = JOBS + JSON.readTree(started.body()).get("jobId").asText();
        long end = System.nanoTime() + 120_000_000_000L;
        while (!Set.of("COMPLETED", "FAILED").contains(JSON.readTree(get(job).body()).get("status").asText())) {
            assertTrue(System.nanoTime() < end, key + " still runs");
            Thread.sleep(50);
        }
        HttpResponse<String> result = get(job + "/result");
        assertEquals(200, result.statusCode(), key + ": " + result.body());
        return JSON.readTree(result.body());
    }

    /** Demos started at once wait for each other, because each one replaces the console; all finish well (E32.4). */
    @Test
    void demosAtTheSameTime() throws Exception {
        ExecutorService threads = Executors.newFixedThreadPool(4);
        try {
            List<Future<JsonNode>> runs = new ArrayList<>();
            for (String key : List.of("KMeans", "PrintHelp", "RPNStack", "LLMExampleDemo2")) {
                runs.add(threads.submit(() -> run(key)));
            }
            for (Future<JsonNode> one : runs) {
                JsonNode result = one.get(5, TimeUnit.MINUTES);
                assertTrue(result.at("/result/success").asBoolean(), result.at("/error").toString());
                assertTrue(result.at("/result/consoleOutput").asText().length() > 0, "console");
            }
        } finally {
            threads.shutdownNow();
        }
    }

    /** The page that the demo creates arrives whole. */
    @Test
    void theChartArrives() throws Exception {
        String page = run("KMeans").at("/result/chartHtml").asText();
        assertTrue(page.contains("Plotly.newPlot"), page);
        assertTrue(page.strip().endsWith("</html>"), page);
    }

    /**
     * All of them, one by one; about two minutes and many jobs in the history, so only on request:
     * {@code -Dit.test=DemosIT -Dstackflow.it.demos=true}.
     */
    @Test
    @EnabledIfSystemProperty(named = "stackflow.it.demos", matches = "true")
    void everyDemo() throws Exception {
        Map<String, String> failed = new TreeMap<>();
        int charts = 0;
        JsonNode demos = JSON.readTree(get(EXAMPLES + "?limit=500").body()).get("items");
        for (JsonNode demo : demos) {
            String key = demo.get("key").asText();
            JsonNode result = run(key);
            if (!result.path("error").isMissingNode() && !result.path("error").isNull()) {
                failed.put(key, result.at("/error/message").asText());
            } else if (!result.at("/result/chartHtml").isMissingNode()) {
                charts++;
            }
        }
        System.out.println(demos.size() + " demos, " + charts + " with a chart, " + failed.size() + " failed:");
        failed.forEach((key, reason) -> System.out.println("  " + key + ": " + reason.lines().findFirst().orElse("")));
        Set<String> expected = new TreeSet<>(FAIL);
        if (!Files.exists(Path.of("config", "local-db.properties"))) { // the same folder as the server of it.sh
            expected.addAll(DATABASE);
        }
        assertEquals(expected, failed.keySet());
    }
}
