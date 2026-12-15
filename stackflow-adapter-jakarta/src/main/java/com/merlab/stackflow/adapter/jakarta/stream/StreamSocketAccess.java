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
package com.merlab.stackflow.adapter.jakarta.stream;

import com.merlab.stackflow.adapter.jakarta.auth.SocketUsers;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.stream.StreamResultDTO;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.pipeline.StreamService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.control.ActivateRequestContext;
import jakarta.inject.Inject;
import jakarta.websocket.Session;
import java.security.Principal;
import java.util.List;

/**
 * Database access for the WebSockets of the streams (I2.2). Their threads belong to no HTTP request, so every call gets a
 * request context of its own. Every user needs the role ANALYST, as in {@code /streams}.
 */
@ApplicationScoped
@ActivateRequestContext
public class StreamSocketAccess {

    /** Results that are read at once; the outputs of a window may be long. */
    private static final int AT_ONCE = 20;

    private final SocketUsers users;
    private final StreamService streams;

    @Inject
    public StreamSocketAccess(SocketUsers users, StreamService streams) {
        this.users = users;
        this.streams = streams;
    }

    /** The name from the handshake; {@code null} without one. */
    static String name(Session session) {
        Principal user = session.getUserPrincipal();
        return user == null ? null : user.getName();
    }

    /** @throws NotFoundException if it is no number */
    static long id(String text) {
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            throw new NotFoundException("Stream not found: " + text);
        }
    }

    /** @throws com.merlab.stackflow.domain.error.StackflowException if the user may not send points to it */
    public void checkMaySend(String username, long id) {
        streams.checkMaySend(username, users.isAdmin(username, Roles.ANALYST), id);
    }

    /**
     * @return the number of the last window
     * @throws com.merlab.stackflow.domain.error.StackflowException if the user may not see it
     */
    public long lastWindow(String username, long id) {
        return streams.get(username, users.isAdmin(username, Roles.ANALYST), id).nextWindow() - 1;
    }

    /** Some results behind a window, the oldest first. The rights are checked again each time. */
    public List<StreamResultDTO> results(String username, long id, long after) {
        return streams.resultsAfter(username, users.isAdmin(username, Roles.ANALYST), id, after, AT_ONCE).stream()
                .map(StreamMapper::toDTO).toList();
    }
}
