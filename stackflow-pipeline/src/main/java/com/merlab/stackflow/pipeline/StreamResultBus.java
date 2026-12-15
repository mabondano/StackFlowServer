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
package com.merlab.stackflow.pipeline;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Tells whoever follows a stream that a new result is stored (I2.2). It carries no data: the subscriber reads what is new
 * with {@link StreamService#resultsAfter}, so nobody misses a window or gets one twice.
 */
@ApplicationScoped
public class StreamResultBus {

    private static final Logger LOG = Logger.getLogger(StreamResultBus.class.getName());

    private final Map<Long, Set<Subscription>> subscriptions = new ConcurrentHashMap<>();

    /** One subscriber of one stream. Closing it again changes nothing. */
    public final class Subscription implements AutoCloseable {

        private final long streamId;
        private final Runnable subscriber;

        private Subscription(long streamId, Runnable subscriber) {
            this.streamId = streamId;
            this.subscriber = subscriber;
        }

        @Override
        public void close() {
            subscriptions.computeIfPresent(streamId, (id, all) -> {
                all.remove(this);
                return all.isEmpty() ? null : all;
            });
        }
    }

    /**
     * @param subscriber called in the thread that calculates the stream, so it must be quick and must not wait
     * @return to be closed when nobody listens any more
     */
    public Subscription subscribe(long streamId, Runnable subscriber) {
        Subscription subscription = new Subscription(streamId, subscriber);
        subscriptions.compute(streamId, (id, all) -> {
            Set<Subscription> set = all == null ? ConcurrentHashMap.newKeySet() : all;
            set.add(subscription);
            return set;
        });
        return subscription;
    }

    /** A subscriber with an error disturbs neither the stream nor the others. */
    void publish(long streamId) {
        for (Subscription subscription : subscriptions.getOrDefault(streamId, Set.of())) {
            try {
                subscription.subscriber.run();
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "A subscriber of stream " + streamId + " failed", e);
            }
        }
    }
}
