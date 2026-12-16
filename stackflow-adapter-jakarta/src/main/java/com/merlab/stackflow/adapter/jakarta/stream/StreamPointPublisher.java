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

import com.merlab.stackflow.pipeline.StreamPoint;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;
import java.util.concurrent.CompletionStage;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;

/** Sends points to a stream from inside the server (I2.3), for example from a source of live prices (I4). */
@ApplicationScoped
public class StreamPointPublisher {

    private final Emitter<StreamPointsMessage> channel;

    @Inject
    public StreamPointPublisher(@Channel(SignalProcessorConsumer.CHANNEL) Emitter<StreamPointsMessage> channel) {
        this.channel = channel;
    }

    /**
     * The sender must be allowed to feed the stream; nobody asks again.
     *
     * @return done when the points are taken; fails with a {@code ConflictException} if the stream does not run or takes its
     *         points from somewhere else, or with a {@code ValidationFailedException} if a point has no time but needs one
     */
    public CompletionStage<Void> send(long streamId, List<StreamPoint> points) {
        return channel.send(new StreamPointsMessage(streamId, points));
    }
}
