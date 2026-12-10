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
package com.merlab.stackflow.adapter.jakarta.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** {@link SocketLogin} (D5.1). */
class SocketLoginTest {

    @Test
    void theTokenComesFromTheHeaderOrFromTheSubprotocols() {
        assertEquals("a.b.c", SocketLogin.token("Bearer a.b.c", null));
        assertEquals("a.b.c", SocketLogin.token(null, "bearer, a.b.c"));
        assertEquals("a.b.c", SocketLogin.token(null, "bearer,a.b.c"));
        assertEquals("first", SocketLogin.token("Bearer first", "bearer, second"));
    }

    @Test
    void nothingElseIsAToken() {
        assertNull(SocketLogin.token(null, null));
        assertNull(SocketLogin.token("Basic YTpi", null));
        for (String protocols : new String[] {"", "bearer", "bearer,", "bearer, ", "a.b.c", "chat, a.b.c", "bearer, a, b"}) {
            assertNull(SocketLogin.token(null, protocols), protocols);
        }
    }
}
