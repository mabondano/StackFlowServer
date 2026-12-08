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
package com.merlab.stackflow.adapter.jakarta.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RequestLogLineTest {

    @Test
    void fullLine() {
        assertEquals("GET /stackflow/api/v1/jobs?status=RUNNING&page=2 -> 200 (12 ms) [correlationId=flowscope.run_42]",
                RequestLogLine.format("GET", "/stackflow/api/v1/jobs", "status=RUNNING&page=2", 200, 12,
                        "flowscope.run_42"));
    }

    @Test
    void withoutQueryAndCorrelationId() {
        assertEquals("POST /stackflow/api/v1/auth/login -> 401 (3 ms)",
                RequestLogLine.format("POST", "/stackflow/api/v1/auth/login", null, 401, 3, null));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            "password=s3cret-Pass                 | password=***",
            "token=eyJhbGciOiJIUzI1NiJ9.x.y         | token=***",
            "apiKey=sfk_live_8d2f&limit=10          | apiKey=***&limit=10",
            "API_KEY=abc                            | API_KEY=***",
            "access_token=abc&refresh_token=def     | access_token=***&refresh_token=***",
            "symbol=EURUSD&secret=x&from=2026-01-01 | symbol=EURUSD&secret=***&from=2026-01-01",
            "status=RUNNING                         | status=RUNNING",
            "flag&password=x                        | flag&password=***"
    })
    void sensitiveQueryValuesAreMasked(String query, String expected) {
        assertEquals(expected, RequestLogLine.maskQuery(query));
    }

    @Test
    void emptyQueryGivesNothing() {
        assertEquals("", RequestLogLine.maskQuery(""));
        assertEquals("", RequestLogLine.maskQuery(null));
    }
}
