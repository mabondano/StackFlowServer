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
package com.merlab.stackflow.scenario;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Tells who listens that there is a new alert (I3.2). It carries no data: everybody reads the own ones with
 * {@link AlertService#alertsAfter}.
 */
@ApplicationScoped
public class AlertBus {

    private static final Logger LOG = Logger.getLogger(AlertBus.class.getName());

    private final Set<Subscription> subscriptions = ConcurrentHashMap.newKeySet();

    /** Closing it again changes nothing. */
    public final class Subscription implements AutoCloseable {

        private final Runnable subscriber;

        private Subscription(Runnable subscriber) {
            this.subscriber = subscriber;
        }

        @Override
        public void close() {
            subscriptions.remove(this);
        }
    }

    /**
     * @param subscriber must be quick and must not wait
     * @return to be closed when nobody listens any more
     */
    public Subscription subscribe(Runnable subscriber) {
        Subscription subscription = new Subscription(subscriber);
        subscriptions.add(subscription);
        return subscription;
    }

    void publish() {
        for (Subscription subscription : subscriptions) {
            try {
                subscription.subscriber.run();
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Somebody could not be told about an alert", e);
            }
        }
    }
}
