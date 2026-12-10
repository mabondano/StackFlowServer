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
package com.merlab.stackflow.jobs;

import com.merlab.stackflow.domain.job.JobId;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Tells whoever follows a job that something new is stored (D5.1). Pure Java (R8).
 *
 * <p>It carries no data: the subscriber reads what is new with {@link JobQueueService#events}. So nobody misses an event
 * or gets one twice, also if the messages of two threads overtake each other.</p>
 */
public class JobEventBus {

    private static final Logger LOG = Logger.getLogger(JobEventBus.class.getName());

    private final Map<JobId, Set<Subscription>> subscriptions = new ConcurrentHashMap<>();

    /** One subscriber of one job. Closing it again changes nothing. */
    public final class Subscription implements AutoCloseable {

        private final JobId jobId;
        private final Runnable subscriber;

        private Subscription(JobId jobId, Runnable subscriber) {
            this.jobId = jobId;
            this.subscriber = subscriber;
        }

        @Override
        public void close() {
            subscriptions.computeIfPresent(jobId, (id, all) -> {
                all.remove(this);
                return all.isEmpty() ? null : all;
            });
        }
    }

    /**
     * @param subscriber called in the thread that works on the job, so it must be quick and must not wait
     * @return to be closed when nobody listens any more
     */
    public Subscription subscribe(JobId jobId, Runnable subscriber) {
        Subscription subscription = new Subscription(jobId, subscriber);
        subscriptions.compute(jobId, (id, all) -> {
            Set<Subscription> set = all == null ? ConcurrentHashMap.newKeySet() : all;
            set.add(subscription);
            return set;
        });
        return subscription;
    }

    /** Tells every subscriber of this job. A subscriber with an error disturbs neither the job nor the others. */
    public void publish(JobId jobId) {
        for (Subscription subscription : subscriptions.getOrDefault(jobId, Set.of())) {
            try {
                subscription.subscriber.run();
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "A subscriber of job " + jobId + " failed", e);
            }
        }
    }

    /** Jobs that somebody follows now. */
    int size() {
        return subscriptions.size();
    }
}
