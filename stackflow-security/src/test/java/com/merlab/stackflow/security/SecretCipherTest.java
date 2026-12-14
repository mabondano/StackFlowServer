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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** F4.1: AES-GCM for the passwords of external databases. */
class SecretCipherTest {

    private static final String KEY = "test-only-key-of-the-secret-cipher-0123";
    private final SecretCipher cipher = new SecretCipher(KEY);

    @Test
    void aPasswordComesBack() {
        String sealed = cipher.encrypt("Ünïcode pässword 42!");
        assertTrue(sealed.startsWith("v1:"));
        assertFalse(sealed.contains("pässword"));
        assertEquals("Ünïcode pässword 42!", cipher.decrypt(sealed));
        assertNotEquals(sealed, cipher.encrypt("Ünïcode pässword 42!"), "a new nonce every time");
        assertEquals("", cipher.decrypt(cipher.encrypt("")));
        String longest = "x".repeat(255);
        assertTrue(cipher.encrypt(longest).length() <= 512, "fits the column");
    }

    @Test
    void aChangedTextOrAnotherKeyIsRefused() {
        String sealed = cipher.encrypt("secret");
        byte[] bytes = java.util.Base64.getDecoder().decode(sealed.substring(3));
        bytes[bytes.length - 1] ^= 1;
        String changed = "v1:" + java.util.Base64.getEncoder().encodeToString(bytes);
        assertThrows(IllegalArgumentException.class, () -> cipher.decrypt(changed));
        assertThrows(IllegalArgumentException.class, () -> new SecretCipher(KEY + "x").decrypt(sealed));
        assertThrows(IllegalArgumentException.class, () -> cipher.decrypt("plain"));
        assertThrows(IllegalArgumentException.class, () -> cipher.decrypt("v1:%%%"));
        assertThrows(IllegalArgumentException.class, () -> new SecretCipher("short"));
        assertThrows(IllegalArgumentException.class, () -> new SecretCipher(null));
    }
}
