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

import com.merlab.stackflow.contract.job.JobEventsDTO;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.LongFunction;

/**
 * What one client of {@code /ws/jobs/{jobId}} gets (D5.1): first the state with all events so far, then every change,
 * and after the final state the end. Pure Java (R8).
 *
 * <p>It sends one message at a time and reads the next news only when the client has taken the last one. So the order is
 * right, and a slow client holds up neither the job nor a thread; it gets more events in fewer messages.</p>
 */
final class JobEventStream {

    /** The connection to the client. */
    interface Channel {

        /** @param sent called once, when the client has taken the message; never if it is gone */
        void send(JobEventsDTO news, Runnable sent);

        /** The job has ended and the client knows everything. */
        void end();

        /** The news could not be read. */
        void fail(RuntimeException error);
    }

    private final LongFunction<JobEventsDTO> reader;
    private final Channel channel;
    private final Executor executor;

    /** Signals not worked off yet; above 0 somebody is busy with them, so there is never a second one. */
    private final AtomicInteger signals = new AtomicInteger();

    private long after;
    private String lastStatus;

    /**
     * @param after  the client already knows the events up to this sequence
     * @param reader the state and the events after a sequence
     */
    JobEventStream(long after, LongFunction<JobEventsDTO> reader, Channel channel, Executor executor) {
        this.after = after;
        this.reader = reader;
        this.channel = channel;
        this.executor = executor;
    }

    /** There may be something new. Never waits; any thread may call it. */
    void signal() {
        if (signals.getAndIncrement() == 0) {
            executor.execute(this::next);
        }
    }

    private void next() {
        int seen = signals.get();
        JobEventsDTO news;
        try {
            news = reader.apply(after);
        } catch (RuntimeException e) {
            channel.fail(e); // signals stays above 0: nothing more is sent
            return;
        }
        if (news.events().isEmpty() && news.status().equals(lastStatus)) {
            done(seen);
            return;
        }
        after = news.nextSequence();
        lastStatus = news.status();
        channel.send(news, () -> {
            if (news.finished()) {
                channel.end();
            } else {
                done(seen);
            }
        });
    }

    private void done(int seen) {
        if (signals.addAndGet(-seen) > 0) {
            executor.execute(this::next);
        }
    }
}
