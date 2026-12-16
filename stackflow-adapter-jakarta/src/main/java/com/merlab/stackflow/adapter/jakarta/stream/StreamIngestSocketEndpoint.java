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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.adapter.jakarta.auth.SocketLogin;
import com.merlab.stackflow.adapter.jakarta.common.SerialQueue;
import com.merlab.stackflow.adapter.jakarta.common.Sockets;
import com.merlab.stackflow.adapter.jakarta.error.ErrorDTOFactory;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.stream.StreamEventBatchDTO;
import com.merlab.stackflow.domain.error.StackflowException;
import com.merlab.stackflow.pipeline.StreamProcessorService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import jakarta.websocket.CloseReason.CloseCodes;
import jakarta.websocket.OnError;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.eclipse.microprofile.context.ManagedExecutor;
import org.eclipse.microprofile.context.ThreadContext;

/**
 * {@code /ws/streams/{id}/ingest} (I2.2): points for a running stream with the {@code sourceType} WEBSOCKET. Every message
 * is a {@link StreamEventBatchDTO}, as in {@code POST /streams/{id}/events}.
 *
 * <p>The server says nothing while all is well. If a message is wrong or the stream does not run, it answers with an
 * {@link ErrorDTO}, takes nothing of that message, and the connection stays open. Without the right to send points it
 * closes with 1008.</p>
 */
@ApplicationScoped
@ServerEndpoint(value = ApiPaths.WebSockets.STREAM_INGEST, subprotocols = SocketLogin.PROTOCOL)
public class StreamIngestSocketEndpoint {

    private static final Logger LOG = Logger.getLogger(StreamIngestSocketEndpoint.class.getName());

    /** In characters; enough for 10000 candles. Not more than {@code quarkus.websocket.max-frame-size}. */
    private static final long MAX_MESSAGE = 4_194_304;

    /** Messages of one client that wait. */
    private static final int MAX_WAITING = 100;

    /** In the user properties of the session; they belong to one connection. */
    private static final String QUEUE = "stackflow.queue";
    private static final String ALLOWED = "stackflow.allowed";

    private final StreamSocketAccess access;
    private final StreamProcessorService processor;
    private final Validator validator;
    private final ErrorDTOFactory errors;
    private final ObjectMapper json;

    /** The methods of a WebSocket run in a network thread, which must not wait for the database. */
    private final Executor executor =
            ManagedExecutor.builder().propagated().cleared(ThreadContext.ALL_REMAINING).build();

    @Inject
    public StreamIngestSocketEndpoint(StreamSocketAccess access, StreamProcessorService processor, Validator validator,
            ErrorDTOFactory errors, ObjectMapper json) {
        this.access = access;
        this.processor = processor;
        this.validator = validator;
        this.errors = errors;
        this.json = json;
    }

    @OnOpen
    public void onOpen(Session session, @PathParam(ApiPaths.Params.ID) String id) {
        SerialQueue queue = new SerialQueue(executor, MAX_WAITING);
        session.getUserProperties().put(QUEUE, queue);
        queue.add(() -> {
            try {
                access.checkMaySend(Sockets.user(session), StreamSocketAccess.id(id));
                session.getUserProperties().put(ALLOWED, true);
            } catch (RuntimeException e) {
                Sockets.refuse(session, e);
            }
        });
    }

    @OnMessage(maxMessageSize = MAX_MESSAGE)
    public void onMessage(Session session, String text, @PathParam(ApiPaths.Params.ID) String id) {
        SerialQueue queue = (SerialQueue) session.getUserProperties().get(QUEUE);
        if (!queue.add(() -> take(session, text, id))) {
            Sockets.close(session, CloseCodes.TRY_AGAIN_LATER, "Too many messages wait; put more points into each one");
        }
    }

    private void take(Session session, String text, String id) {
        if (!session.getUserProperties().containsKey(ALLOWED)) {
            return; // the connection is being closed
        }
        ErrorDTO problem = null;
        try {
            StreamEventBatchDTO batch = json.readValue(text, StreamEventBatchDTO.class);
            if (batch == null) {
                problem = errors.invalidJson(null, "must not be empty", null);
            } else {
                Set<ConstraintViolation<StreamEventBatchDTO>> violations = validator.validate(batch);
                if (violations.isEmpty()) {
                    processor.accept(StreamSocketAccess.id(id), "WEBSOCKET", StreamMapper.toPoints(batch));
                } else {
                    problem = errors.validationFailed(violations, null);
                }
            }
        } catch (JsonProcessingException e) {
            problem = errors.invalidJson(null, "not a batch of points", null);
        } catch (StackflowException e) {
            problem = errors.from(e, null);
        } catch (RuntimeException e) {
            Sockets.refuse(session, e);
        }
        if (problem != null) {
            answer(session, problem);
        }
    }

    private void answer(Session session, ErrorDTO problem) {
        try {
            session.getAsyncRemote().sendText(json.writeValueAsString(problem));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Usually a client that has gone without a goodbye. */
    @OnError
    public void onError(Session session, Throwable error) {
        LOG.log(Level.FINE, "Connection to a stream lost", error);
    }
}
