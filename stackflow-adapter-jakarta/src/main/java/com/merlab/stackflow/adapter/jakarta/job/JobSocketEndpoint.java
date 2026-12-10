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
package com.merlab.stackflow.adapter.jakarta.job;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.adapter.jakarta.auth.SocketLogin;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.job.JobEventsDTO;
import com.merlab.stackflow.domain.error.StackflowException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.jobs.JobEventBus;
import com.merlab.stackflow.jobs.JobEventBusBean;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.websocket.CloseReason;
import jakarta.websocket.CloseReason.CloseCodes;
import jakarta.websocket.OnClose;
import jakarta.websocket.OnError;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;
import java.io.IOException;
import java.security.Principal;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.eclipse.microprofile.context.ManagedExecutor;
import org.eclipse.microprofile.context.ThreadContext;

/**
 * {@code /ws/jobs/{jobId}} (D5.1, DISENO_REST_UNIFICADO §5.5): the events of a job while they happen. Every message is a
 * {@link JobEventsDTO}, as in {@code GET /jobs/{jobId}/events}: the first one at once, with everything so far (or after
 * {@code ?after=}), the others with what is new. After the final state the server closes with 1000.
 *
 * <p>The host has checked the token in the handshake ({@link SocketLogin}) and gives the user as principal. Without one,
 * or if the user may not see the job, the server closes with 1008 and says why. The client has nothing to send.</p>
 */
@ApplicationScoped
@ServerEndpoint(value = ApiPaths.WebSockets.JOB_EVENTS, subprotocols = SocketLogin.PROTOCOL)
public class JobSocketEndpoint {

    private static final Logger LOG = Logger.getLogger(JobSocketEndpoint.class.getName());

    /** In the user properties of the session; they belong to one connection. */
    private static final String SUBSCRIPTION = "stackflow.subscription";

    /** A client that takes nothing for so long is gone. */
    private static final long SEND_TIMEOUT_MS = 30_000;

    private final JobSocketReader reader;
    private final JobEventBus bus;
    private final ObjectMapper json;

    /** The methods of a WebSocket run in a network thread, which must not wait for the database or a client. */
    private final Executor executor =
            ManagedExecutor.builder().propagated().cleared(ThreadContext.ALL_REMAINING).build();

    @Inject
    public JobSocketEndpoint(JobSocketReader reader, JobEventBusBean bus, ObjectMapper json) {
        this.reader = reader;
        this.bus = bus;
        this.json = json;
    }

    @OnOpen
    public void onOpen(Session session, @PathParam(ApiPaths.Params.JOB_ID) String jobId) {
        executor.execute(() -> {
            try {
                follow(session, jobId);
            } catch (RuntimeException e) {
                refuse(session, e);
            }
        });
    }

    private void follow(Session session, String jobId) {
        Principal user = session.getUserPrincipal();
        String name = user == null ? null : user.getName();
        boolean admin = reader.isAdmin(name);
        JobId id = JobMapper.toId(jobId);
        session.getAsyncRemote().setSendTimeout(SEND_TIMEOUT_MS);
        JobEventStream stream = new JobEventStream(after(session), after -> reader.read(name, admin, id, after),
                new SessionChannel(session), executor);
        // first subscribe, then read: a change in between is heard
        session.getUserProperties().put(SUBSCRIPTION, bus.subscribe(id, stream::signal));
        if (!session.isOpen()) {
            onClose(session); // gone before there was a subscription to close
            return;
        }
        stream.signal();
    }

    private static long after(Session session) {
        List<String> values = session.getRequestParameterMap().getOrDefault("after", List.of());
        try {
            long after = values.isEmpty() || values.get(0).isBlank() ? 0 : Long.parseLong(values.get(0).trim());
            if (after >= 0) {
                return after;
            }
        } catch (NumberFormatException e) {
            // same answer as for a negative number
        }
        throw new ValidationFailedException("after must be a whole number from 0 on");
    }

    @OnClose
    public void onClose(Session session) {
        if (session.getUserProperties().remove(SUBSCRIPTION) instanceof JobEventBus.Subscription subscription) {
            subscription.close();
        }
    }

    /** Usually a client that has gone without a goodbye; {@link #onClose} follows. */
    @OnError
    public void onError(Session session, Throwable error) {
        LOG.log(Level.FINE, "Connection of a job lost", error);
    }

    private static void refuse(Session session, RuntimeException error) {
        if (error instanceof StackflowException expected) {
            close(session, CloseCodes.VIOLATED_POLICY, expected.getMessage());
        } else if (session.isOpen()) {
            LOG.log(Level.SEVERE, "The events of a job could not be sent", error);
            close(session, CloseCodes.UNEXPECTED_CONDITION, "Unexpected error. The server log has the cause.");
        }
    }

    private static void close(Session session, CloseCodes code, String reason) {
        try {
            // the protocol allows 123 bytes; a wrong id in the message may be longer
            session.close(new CloseReason(code, reason.length() <= 100 ? reason : reason.substring(0, 100)));
        } catch (IOException e) {
            LOG.log(Level.FINE, "The client was already gone", e);
        }
    }

    private final class SessionChannel implements JobEventStream.Channel {

        private final Session session;

        private SessionChannel(Session session) {
            this.session = session;
        }

        @Override
        public void send(JobEventsDTO news, Runnable sent) {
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
                    LOG.log(Level.FINE, "Connection of a job lost", result.getException());
                    close(session, CloseCodes.GOING_AWAY, "The client does not take the messages");
                }
            });
        }

        @Override
        public void end() {
            close(session, CloseCodes.NORMAL_CLOSURE, "The job has ended");
        }

        @Override
        public void fail(RuntimeException error) {
            refuse(session, error);
        }
    }
}
