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
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

/**
 * The Quarkus host starts, serves the index page under /stackflow and reports itself alive.
 * In a {@code @QuarkusTest}, REST Assured already uses the root path ({@code /stackflow}) as its base path.
 */
@QuarkusTest
class HostQuarkusTest {

    @Test
    void indexPageIsServedUnderTheRootPath() {
        given().when().get("/")
                .then().statusCode(200)
                .body(containsString("StackFlowServer"))
                .body(containsString("/stackflow/api/v1"));
    }

    @Test
    void liveHealthIsUp() {
        given().when().get("/q/health/live")
                .then().statusCode(200)
                .body("status", equalTo("UP"));
    }
}
