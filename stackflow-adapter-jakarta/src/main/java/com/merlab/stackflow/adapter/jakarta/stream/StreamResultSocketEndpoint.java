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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.adapter.jakarta.auth.SocketLogin;
import com.merlab.stackflow.adapter.jakarta.common.SocketFeed;
import com.merlab.stackflow.adapter.jakarta.common.Sockets;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.stream.StreamResultDTO;
import com.merlab.stackflow.pipeline.StreamResultBus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.websocket.OnClose;
import jakarta.websocket.OnError;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.eclipse.microprofile.context.ManagedExecutor;
import org.eclipse.microprofile.context.ThreadContext;

/**
 * {@code /ws/streams/{id}/results} (I2.2): the results of a stream as soon as they are there. Every message is a
 * {@link StreamResultDTO}, one for each window, in order.
 *
 * <p>It begins with the next window, or with {@code ?after=} behind that window ({@code -1} for all that are stored), so a
 * client that was away misses nothing. The connection stays open when the stream stops. Who may not see the stream gets
 * 1008. The client has nothing to send.</p>
 */
@ApplicationScoped
@ServerEndpoint(value = ApiPaths.WebSockets.STREAM_RESULTS, subprotocols = SocketLogin.PROTOCOL)
public class StreamResultSocketEndpoint {

    private static final Logger LOG = Logger.getLogger(StreamResultSocketEndpoint.class.getName());

    /** In the user properties of the session; they belong to one connection. */
    private static final String SUBSCRIPTION = "stackflow.subscription";

    private final StreamSocketAccess access;
    private final StreamResultBus bus;
    private final ObjectMapper json;

    /** The methods of a WebSocket run in a network thread, which must not wait for the database or a client. */
    private final Executor executor =
            ManagedExecutor.builder().propagated().cleared(ThreadContext.ALL_REMAINING).build();

    @Inject
    public StreamResultSocketEndpoint(StreamSocketAccess access, StreamResultBus bus, ObjectMapper json) {
        this.access = access;
        this.bus = bus;
        this.json = json;
    }

    @OnOpen
    public void onOpen(Session session, @PathParam(ApiPaths.Params.ID) String id) {
        executor.execute(() -> {
            try {
                follow(session, StreamSocketAccess.id(id));
            } catch (RuntimeException e) {
                Sockets.refuse(session, e);
            }
        });
    }

    private void follow(Session session, long id) {
        String name = Sockets.user(session);
        long after = Sockets.after(session, -1, access.lastWindow(name, id));
        SocketFeed<StreamResultDTO> feed = new SocketFeed<>(after, last -> access.results(name, id, last),
                StreamResultDTO::windowIndex, Sockets.channel(session, json), executor);
        // first subscribe, then read: a result in between is heard
        session.getUserProperties().put(SUBSCRIPTION, bus.subscribe(id, feed::signal));
        if (!session.isOpen()) {
            onClose(session); // gone before there was a subscription to close
            return;
        }
        feed.signal();
    }

    @OnClose
    public void onClose(Session session) {
        if (session.getUserProperties().remove(SUBSCRIPTION) instanceof StreamResultBus.Subscription subscription) {
            subscription.close();
        }
    }

    /** Usually a client that has gone without a goodbye; {@link #onClose} follows. */
    @OnError
    public void onError(Session session, Throwable error) {
        LOG.log(Level.FINE, "Connection of a stream lost", error);
    }
}
