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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.contract.admin.MetricsDTO;
import com.merlab.stackflow.contract.alert.AlertExamples;
import com.merlab.stackflow.jobs.WorkerServiceBean;
import com.merlab.stackflow.scenario.AlertWatcher;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

/** {@code /admin/metrics}, {@code /admin/components}, Prometheus and the alerts of the server (group K). */
@QuarkusTest
class MonitorResourceTest {

    private static final String METRICS = "/api/v1/admin/metrics";
    private static final String COMPONENTS = "/api/v1/admin/components";
    private static final String PROMETHEUS = "/q/metrics";
    private static final String RULES = "/api/v1/alert-rules";

    @Inject
    AlertWatcher alerts;

    @Test
    void allNumbersAreThere() {
        Map<String, ?> values = TestAuth.given().when().get(METRICS).then().statusCode(200)
                .body("takenAt.endsWith('Z')", equalTo(true)).extract().path("values");
        assertTrue(values.keySet().containsAll(MetricsDTO.STANDARD), values.toString());
        assertTrue(values.containsKey("batch.running") && values.containsKey("jobs.serial.waiting"), values.toString());
    }

    /** Threads that help a job write its ids into the log, too (K2.2). */
    @Test
    void theHelpersOfAJobKnowItsIds() throws Exception {
        CompletableFuture<String> seen = new CompletableFuture<>();
        MDC.put("jobId", "4711");
        try {
            WorkerServiceBean.withLogContext(work -> new Thread(work).start())
                    .execute(() -> seen.complete(MDC.get("jobId")));
        } finally {
            MDC.remove("jobId");
        }
        assertEquals("4711", seen.get(10, TimeUnit.SECONDS));
    }

    /** The same numbers, and those of Quarkus. */
    @Test
    void prometheusReadsThem() {
        TestAuth.given().accept("text/plain").when().get(PROMETHEUS).then().statusCode(200)
                .body(containsString("stackflow_jobs_pending"), containsString("stackflow_streams_running"),
                        containsString("stackflow_jvm_heap_used_bytes"), containsString("http_server_requests"));
    }

    @Test
    void theComponentsAreChecked() {
        TestAuth.given().when().get(COMPONENTS).then().statusCode(200)
                .body("name[0]", equalTo("database"), "status[0]", equalTo("UP"),
                        "properties[0].product", equalTo("MariaDB"), "version[0]", containsString("."))
                .body("find { it.name == 'merlabcore' }.status", equalTo("UP"))
                .body("find { it.name == 'modelforge' }.status", equalTo("NOT_INSTALLED"))
                .body("find { it.name == 'storage' }.status", equalTo("UP"))
                .body("find { it.name == 'messaging' }.kind", equalTo("MESSAGING"));
    }

    @Test
    void onlyForAnAdmin() {
        for (String path : new String[]{METRICS, COMPONENTS, PROMETHEUS, PROMETHEUS + "/"}) {
            TestAuth.givenAs("ANALYST").when().get(path).then().statusCode(403).body("code", equalTo("FORBIDDEN"));
            RestAssured.given().when().get(path).then().statusCode(401).body("code", equalTo("UNAUTHORIZED"));
        }
    }

    @Test
    void aRuleWithoutStreamWatchesTheServer() {
        TestUser.with("monitor-admin", List.of("ADMIN"), token -> {
            as(token).body(AlertExamples.CREATE_MEMORY.replace("jvm.heap", "jvm.hope")).when().post(RULES).then()
                    .statusCode(400).body("details[0].field", equalTo("metric"),
                            "details[0].message", containsString("jvm.heap.used.percent"));
            int rule = as(token).body(AlertExamples.CREATE_MEMORY.replace(":90", ":0")).when().post(RULES).then()
                    .statusCode(201).body("streamId", nullValue()).extract().path("id");
            alerts.checkServer();
            alerts.checkServer(); // it rests now
            as(token).when().get("/api/v1/alerts?state=OPEN").then().statusCode(200)
                    .body("total", equalTo(1), "items[0].ruleId", equalTo(rule), "items[0].streamId", nullValue(),
                            "items[0].value", greaterThan(0f), "items[0].severity", equalTo("CRITICAL"));
        });
    }

    private static RequestSpecification as(String token) {
        return RestAssured.given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON);
    }
}
