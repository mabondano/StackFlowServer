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

import static com.merlab.stackflow.host.TestAuth.given;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@code RequestLoggingFilter} (B3.2): one line per request, without bodies or secrets. */
@QuarkusTest
class RequestLoggingTest {

    private static final String CLIENT_ID = "flowscope.run_42";

    private final List<String> lines = new CopyOnWriteArrayList<>();
    private final Handler capture = new Handler() {
        @Override
        public void publish(LogRecord record) {
            lines.add(record.getMessage());
        }

        @Override
        public void flush() {
        }

        @Override
        public void close() {
        }
    };
    private final Logger logger = Logger.getLogger("com.merlab.stackflow.request");

    @BeforeEach
    void attach() {
        logger.addHandler(capture);
    }

    @AfterEach
    void detach() {
        logger.removeHandler(capture);
    }

    @Test
    void oneLineWithMethodPathStatusAndCorrelationId() {
        given().header("X-Correlation-Id", CLIENT_ID).when().get("/api/v1/error-check/not-found")
                .then().statusCode(404);

        assertTrue(lines.stream().anyMatch(line -> line.startsWith("GET /stackflow/api/v1/error-check/not-found -> 404 (")
                && line.endsWith(" ms) [correlationId=" + CLIENT_ID + "]")), "log lines: " + lines);
    }

    @Test
    void bodyHeadersAndSecretQueryValuesStayOutOfTheLog() {
        String token = TestAuth.token(); // a real token since C3.3 (AuthFilter); it must not reach the log
        RestAssured.given().header("X-Correlation-Id", CLIENT_ID)
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body("{\"username\":\"merly\",\"password\":\"s3cret-Pass\"}")
                .when().post("/api/v1/json-check/login?apiKey=sfk_live_8d2f&lang=en")
                .then().statusCode(200);

        String line = lines.stream().filter(l -> l.startsWith("POST ")).findFirst().orElseThrow();
        assertTrue(line.contains("apiKey=***&lang=en"), line);
        assertFalse(line.contains("s3cret-Pass"), line);
        assertFalse(line.contains("sfk_live_8d2f"), line);
        assertFalse(line.contains(token), line);
        assertFalse(line.contains("merly"), line);
    }

    @Test
    void unknownPathIsLoggedToo() {
        given().when().get("/api/v1/no-such-endpoint").then().statusCode(404);

        assertTrue(lines.stream().anyMatch(line -> line.startsWith("GET /stackflow/api/v1/no-such-endpoint -> 404")),
                "log lines: " + lines);
    }
}
