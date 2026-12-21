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

import com.merlab.stackflow.security.IssuedToken;
import com.merlab.stackflow.security.JwtService;
import com.merlab.stackflow.security.LoginSession;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@code JwtServiceBean} (C3.1) with the configuration of the application: secret and lifetime of 8 hours. */
@QuarkusTest
class JwtConfigTest {

    @Inject
    JwtService jwt;

    @Test
    void theConfiguredServiceIssuesEightHourTokens() {
        IssuedToken issued = jwt.issue("grace", List.of("ANALYST"),
                new LoginSession(Instant.now(), Long.MAX_VALUE));
        Duration left = Duration.between(Instant.now(), issued.expiresAt());
        assertTrue(left.compareTo(Duration.ofHours(8)) <= 0 && left.compareTo(Duration.ofMinutes(479)) > 0,
                left::toString);
        assertEquals(List.of("ANALYST"), jwt.verify(issued.token()).orElseThrow().roles());
    }
}
