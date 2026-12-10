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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** {@link ApiKeySecrets} (C3.5). */
class ApiKeySecretsTest {

    @Test
    void aSecretIsLongRandomAndRecognisable() {
        String secret = ApiKeySecrets.create();
        assertTrue(secret.matches("sfk_[A-Za-z0-9_-]{43}"), "sfk_ and 43 characters");
        assertNotEquals(secret, ApiKeySecrets.create());
        assertEquals(secret.substring(0, 8), ApiKeySecrets.prefix(secret));
    }

    /** Known value of SHA-256 ("abc", FIPS 180-2). */
    @Test
    void theHashIsSha256InHex() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", ApiKeySecrets.hash("abc"));
    }
}
