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
package com.merlab.stackflow.adapter.jakarta.common;

import java.util.Iterator;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.LongFunction;
import java.util.function.ToLongFunction;

/**
 * What one client of a WebSocket gets (I2.2, I3.2): one message for each stored thing, such as the result of a window or an
 * alert, in the order of their numbers. Pure Java (R8).
 *
 * <p>The next message goes out when the client has taken the last one. So a slow client holds up neither the server nor a
 * thread, and it misses nothing that is still stored.</p>
 */
public final class SocketFeed<T> {

    /** The connection to the client. */
    public interface Channel<T> {

        /** @param sent called once, when the client has taken the message; never if it is gone */
        void send(T news, Runnable sent);

        /** The news could not be read. */
        void fail(RuntimeException error);
    }

    private final LongFunction<List<T>> reader;
    private final ToLongFunction<T> number;
    private final Channel<T> channel;
    private final Executor executor;

    /** Signals not worked off yet; above 0 somebody is busy with them, so there is never a second one. */
    private final AtomicInteger signals = new AtomicInteger();

    private long after;

    /**
     * @param after  the client gets what comes behind this number
     * @param reader some things behind a number, the smallest first; none if there is nothing new
     * @param number the number of a thing
     */
    public SocketFeed(long after, LongFunction<List<T>> reader, ToLongFunction<T> number, Channel<T> channel,
            Executor executor) {
        this.after = after;
        this.reader = reader;
        this.number = number;
        this.channel = channel;
        this.executor = executor;
    }

    /** There may be something new. Never waits; any thread may call it. */
    public void signal() {
        if (signals.getAndIncrement() == 0) {
            executor.execute(this::read);
        }
    }

    private void read() {
        int seen = signals.get();
        List<T> news;
        try {
            news = reader.apply(after);
        } catch (RuntimeException e) {
            channel.fail(e); // signals stays above 0: nothing more is sent
            return;
        }
        if (!news.isEmpty()) {
            send(news.iterator());
        } else if (signals.addAndGet(-seen) > 0) {
            executor.execute(this::read);
        }
    }

    private void send(Iterator<T> rest) {
        if (!rest.hasNext()) {
            executor.execute(this::read); // perhaps there are more
            return;
        }
        T result = rest.next();
        after = number.applyAsLong(result);
        channel.send(result, () -> send(rest));
    }
}
