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
package com.merlab.stackflow.adapter.market;

import com.fasterxml.jackson.databind.JsonNode;
import java.net.URI;

/** How one exchange speaks. */
interface Exchange {

    /** For people. */
    String name();

    URI uri(String symbol);

    /** The first message; {@code null} if the address says it all. */
    String subscription(String symbol);

    /**
     * @return {@code null} if the message has no price
     * @throws UnknownSymbolException if the exchange does not have the symbol
     * @throws IllegalStateException  if it refuses for another reason
     */
    Quote read(JsonNode message);

    /** @param time in milliseconds since 1970 */
    record Quote(long time, double bid, double ask) {
    }

    /** Trying again would not help. */
    final class UnknownSymbolException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        UnknownSymbolException(String message) {
            super(message);
        }
    }
}
