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

import com.merlab.stackflow.pipeline.StreamProcessorService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.reactive.messaging.Incoming;

/**
 * Takes points from messages (I2.3; {@code SignalProcessorMDB} in v1), for running streams with the {@code sourceType}
 * MESSAGING. The channel lies in the memory of this server; a broker such as Kafka may feed it later, only with
 * settings (DA-021).
 */
@ApplicationScoped
public class SignalProcessorConsumer {

    /** Where the messages come from. */
    public static final String CHANNEL = "stream-points";

    private final StreamProcessorService processor;

    @Inject
    public SignalProcessorConsumer(StreamProcessorService processor) {
        this.processor = processor;
    }

    /** It only puts the points into the buffer, so it may run in a network thread. An error goes back to the sender. */
    @Incoming(CHANNEL)
    public void take(StreamPointsMessage message) {
        processor.accept(message.streamId(), "MESSAGING", message.points());
    }
}
