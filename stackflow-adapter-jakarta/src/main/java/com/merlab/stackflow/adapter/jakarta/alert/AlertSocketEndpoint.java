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
package com.merlab.stackflow.adapter.jakarta.alert;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.adapter.jakarta.auth.SocketLogin;
import com.merlab.stackflow.adapter.jakarta.common.SocketFeed;
import com.merlab.stackflow.adapter.jakarta.common.Sockets;
import com.merlab.stackflow.contract.alert.AlertDTO;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.scenario.AlertBus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.websocket.OnClose;
import jakarta.websocket.OnError;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.ServerEndpoint;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.eclipse.microprofile.context.ManagedExecutor;
import org.eclipse.microprofile.context.ThreadContext;

/**
 * {@code /ws/alerts} (I3.2): the alerts of the user as soon as they are there; an ADMIN gets all. Every message is an
 * {@link AlertDTO}. It begins with the next alert, or with {@code ?after=} behind that id ({@code 0} for all). The client
 * has nothing to send.
 */
@ApplicationScoped
@ServerEndpoint(value = ApiPaths.WebSockets.ALERTS, subprotocols = SocketLogin.PROTOCOL)
public class AlertSocketEndpoint {

    private static final Logger LOG = Logger.getLogger(AlertSocketEndpoint.class.getName());

    /** In the user properties of the session; they belong to one connection. */
    private static final String SUBSCRIPTION = "stackflow.subscription";

    private final AlertSocketAccess access;
    private final AlertBus bus;
    private final ObjectMapper json;

    /** The methods of a WebSocket run in a network thread, which must not wait for the database or a client. */
    private final Executor executor =
            ManagedExecutor.builder().propagated().cleared(ThreadContext.ALL_REMAINING).build();

    @Inject
    public AlertSocketEndpoint(AlertSocketAccess access, AlertBus bus, ObjectMapper json) {
        this.access = access;
        this.bus = bus;
        this.json = json;
    }

    @OnOpen
    public void onOpen(Session session) {
        executor.execute(() -> {
            try {
                follow(session);
            } catch (RuntimeException e) {
                Sockets.refuse(session, e);
            }
        });
    }

    private void follow(Session session) {
        String name = Sockets.user(session);
        long after = Sockets.after(session, 0, access.last(name));
        SocketFeed<AlertDTO> feed = new SocketFeed<>(after, last -> access.after(name, last), AlertDTO::id,
                Sockets.channel(session, json), executor);
        // first subscribe, then read: an alert in between is heard
        session.getUserProperties().put(SUBSCRIPTION, bus.subscribe(feed::signal));
        if (!session.isOpen()) {
            onClose(session); // gone before there was a subscription to close
            return;
        }
        feed.signal();
    }

    @OnClose
    public void onClose(Session session) {
        if (session.getUserProperties().remove(SUBSCRIPTION) instanceof AlertBus.Subscription subscription) {
            subscription.close();
        }
    }

    /** Usually a client that has gone without a goodbye; {@link #onClose} follows. */
    @OnError
    public void onError(Session session, Throwable error) {
        LOG.log(Level.FINE, "Connection for alerts lost", error);
    }
}
