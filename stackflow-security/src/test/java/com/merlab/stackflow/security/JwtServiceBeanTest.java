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
package com.merlab.stackflow.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** {@link JwtServiceBean} (C3.1) with and without a configured secret. */
class JwtServiceBeanTest {

    @Test
    void withASecretTokensGoAndComeBack() {
        JwtServiceBean bean = new JwtServiceBean(Optional.of("a-test-secret-for-the-service-0123456789"),
                Duration.ofHours(8));
        IssuedToken issued = bean.issue("ada", List.of("VIEWER"));
        Duration left = Duration.between(Instant.now(), issued.expiresAt());
        assertTrue(left.compareTo(Duration.ofHours(8)) <= 0 && left.compareTo(Duration.ofHours(7)) > 0, left::toString);
        assertEquals("ada", bean.verify(issued.token()).orElseThrow().username());
    }

    @Test
    void withoutSecretTheErrorNamesTheKeyAndTheFile() {
        JwtServiceBean bean = new JwtServiceBean(Optional.empty(), Duration.ofHours(8));
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> bean.issue("ada", List.of()));
        assertTrue(e.getMessage().contains("stackflow.jwt.secret"), e.getMessage());
        assertTrue(e.getMessage().contains("config/stackflow.local.properties"), e.getMessage());
        assertThrows(IllegalStateException.class,
                () -> new JwtServiceBean(Optional.of("CHANGE_ME"), Duration.ofHours(8)).verify("x"));
    }
}
