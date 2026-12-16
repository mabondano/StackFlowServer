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
package com.merlab.stackflow.adapter.jakarta.common;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.domain.error.StackflowException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import jakarta.websocket.CloseReason;
import jakarta.websocket.CloseReason.CloseCodes;
import jakarta.websocket.Session;
import java.io.IOException;
import java.security.Principal;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/** What all WebSocket endpoints do in the same way (D5.1, I2.2). */
public final class Sockets {

    private static final Logger LOG = Logger.getLogger(Sockets.class.getName());

    /** A client that takes nothing for so long is gone. */
    private static final long SEND_TIMEOUT_MS = 30_000;

    private Sockets() {
    }

    /** The name from the handshake; {@code null} without one. */
    public static String user(Session session) {
        Principal user = session.getUserPrincipal();
        return user == null ? null : user.getName();
    }

    /** Sends everything as JSON and closes the connection of a client that does not take it. */
    public static <T> SocketFeed.Channel<T> channel(Session session, ObjectMapper json) {
        session.getAsyncRemote().setSendTimeout(SEND_TIMEOUT_MS);
        return new SocketFeed.Channel<>() {

            @Override
            public void send(T news, Runnable sent) {
                String text;
                try {
                    text = json.writeValueAsString(news);
                } catch (JsonProcessingException e) {
                    fail(new IllegalStateException(e));
                    return;
                }
                session.getAsyncRemote().sendText(text, result -> {
                    if (result.isOK()) {
                        sent.run();
                    } else {
                        LOG.log(Level.FINE, "Connection lost", result.getException());
                        close(session, CloseCodes.GOING_AWAY, "The client does not take the messages");
                    }
                });
            }

            @Override
            public void fail(RuntimeException error) {
                refuse(session, error);
            }
        };
    }

    /** Closes with 1008 and the message of an expected error, or with 1011 and an entry in the log. */
    public static void refuse(Session session, RuntimeException error) {
        if (error instanceof StackflowException expected) {
            close(session, CloseCodes.VIOLATED_POLICY, expected.getMessage());
        } else if (session.isOpen()) {
            LOG.log(Level.SEVERE, "The WebSocket " + session.getRequestURI() + " has failed", error);
            close(session, CloseCodes.UNEXPECTED_CONDITION, "Unexpected error. The server log has the cause.");
        }
    }

    public static void close(Session session, CloseCodes code, String reason) {
        try {
            // the protocol allows 123 bytes; a wrong id in the message may be longer
            session.close(new CloseReason(code, reason.length() <= 100 ? reason : reason.substring(0, 100)));
        } catch (IOException e) {
            LOG.log(Level.FINE, "The client was already gone", e);
        }
    }

    /**
     * The whole number in {@code ?after=}.
     *
     * @param missing the answer without one
     * @throws ValidationFailedException if it is no number, or too small
     */
    public static long after(Session session, long smallest, long missing) {
        List<String> values = session.getRequestParameterMap().getOrDefault("after", List.of());
        try {
            long after = values.isEmpty() || values.get(0).isBlank() ? missing : Long.parseLong(values.get(0).trim());
            if (after >= smallest) {
                return after;
            }
        } catch (NumberFormatException e) {
            // same answer as for a number that is too small
        }
        throw new ValidationFailedException("after must be a whole number from " + smallest + " on");
    }
}
