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
package com.merlab.stackflow.ports;

import java.util.List;
import java.util.Map;

/**
 * Something that feeds a stream by itself, such as an exchange with live prices or a recorded file (I4.1). It only reads:
 * no source can place an order.
 */
public interface StreamSourcePort {

    /** The {@code sourceType} of its streams, such as {@code KRAKEN}. */
    String type();

    /**
     * Before a stream is saved and before it starts. It asks nobody on the internet.
     *
     * @param username whose stream it is
     * @param settings what the user has chosen, such as {@code symbol}
     * @param timed    whether the windows need the time of each point
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException if a setting is wrong; the detail names it
     * @throws com.merlab.stackflow.domain.error.NotFoundException         if the user has no such data
     */
    void check(String username, Map<String, Object> settings, boolean timed);

    /**
     * Begins to send and comes back at once. If the connection is lost, the source tries again until it is closed.
     *
     * @param settings checked before
     */
    Connection open(String username, Map<String, Object> settings, Receiver receiver);

    /** A source that sends. */
    interface Connection extends AutoCloseable {

        /** No more points. Never waits; any thread may call it, also more than once. */
        @Override
        void close();
    }

    /** The stream. One thread at a time calls it, and not any more after {@link #ended}. */
    interface Receiver {

        /**
         * @param timestamp in milliseconds since 1970; {@code null} if the source has none
         * @param values    one for each channel
         */
        void point(Long timestamp, List<Double> values);

        /** How many points find room now; a live source need not ask, then the oldest ones are lost. */
        int room();

        /**
         * The stream goes on, but nothing comes at the moment.
         *
         * @param message for people; {@code null} when all is well again
         */
        void problem(String message);

        /**
         * Nothing comes any more.
         *
         * @param error why, for people; {@code null} at the normal end, then the points that wait are still calculated
         */
        void ended(String error);
    }
}
