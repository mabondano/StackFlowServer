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

/**
 * Where a WebSocket client puts its login token (D5.1): in the handshake, {@code Authorization: Bearer <token>} as
 * everywhere else. JavaScript in a browser cannot set that header, so it names two subprotocols instead:
 * {@code new WebSocket(url, ['bearer', token])}. Never in the URL: addresses end up in logs. Pure Java (R8).
 */
public final class SocketLogin {

    /** The subprotocol the server confirms. */
    public static final String PROTOCOL = "bearer";

    private SocketLogin() {
    }

    /**
     * @param authorization header {@code Authorization}; may be {@code null}
     * @param protocols     header {@code Sec-WebSocket-Protocol}, for example {@code bearer, eyJ…}; may be {@code null}
     * @return the token, or {@code null} without one
     */
    public static String token(String authorization, String protocols) {
        if (authorization != null) {
            return AuthMapper.bearerToken(authorization);
        }
        String[] names = protocols == null ? new String[0] : protocols.split(",");
        return names.length == 2 && PROTOCOL.equals(names[0].trim()) && !names[1].isBlank() ? names[1].trim() : null;
    }
}
