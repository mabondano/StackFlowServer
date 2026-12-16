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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.adapter.market.Exchange.Quote;
import com.merlab.stackflow.adapter.market.Exchange.UnknownSymbolException;
import com.merlab.stackflow.ports.StreamSourcePort;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;

/**
 * The prices of one symbol for one stream (I4.3). If the connection is lost, it tries again after 1, 2, 4 … 60 seconds,
 * until somebody closes it.
 *
 * <p>The methods that call the stream hold the lock of this object; {@link #close} must not need it, because the stream
 * calls it while it holds its own lock.</p>
 */
final class ExchangeFeed implements StreamSourcePort.Connection {

    private static final ObjectMapper JSON = new ObjectMapper();

    /** How often the connection is looked at, and how long it may say nothing at all. */
    private static final long WATCH_SECONDS = 30;
    private static final long SILENCE_NANOS = 60_000_000_000L;

    private static final long LONGEST_PAUSE = 60;

    private final Exchange exchange;
    private final String symbol;
    private final List<String> values;
    private final MarketClient client;
    private final StreamSourcePort.Receiver receiver;

    private volatile boolean closed;
    private volatile Attempt current;
    private int failures;
    private boolean told;
    private Quote last;

    ExchangeFeed(Exchange exchange, String symbol, List<String> values, MarketClient client,
            StreamSourcePort.Receiver receiver) {
        this.exchange = exchange;
        this.symbol = symbol;
        this.values = values;
        this.client = client;
        this.receiver = receiver;
    }

    synchronized void connect() {
        if (closed) {
            return;
        }
        Attempt attempt = new Attempt();
        current = attempt;
        client.connect(exchange.uri(symbol), attempt).whenComplete((socket, error) -> {
            if (error != null) {
                lost(attempt, reason(error));
            }
        });
        client.later(() -> watch(attempt), WATCH_SECONDS);
    }

    @Override
    public void close() {
        closed = true;
        Attempt attempt = current;
        if (attempt != null) {
            attempt.abort();
        }
    }

    private static String reason(Throwable error) {
        Throwable cause = error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
        return cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
    }

    private synchronized void lost(Attempt attempt, String reason) {
        if (closed || attempt != current) {
            return;
        }
        current = null;
        attempt.abort();
        tell("No connection to " + exchange.name() + " (" + reason + "); the server tries again");
        client.later(this::connect, Math.min(LONGEST_PAUSE, 1L << Math.min(failures, 6)));
        failures++;
    }

    /** Only the first problem in a row. */
    private void tell(String problem) {
        if (!told) {
            told = true;
            receiver.problem(problem);
        }
    }

    private synchronized void watch(Attempt attempt) {
        if (closed || attempt != current) {
            return;
        }
        if (System.nanoTime() - attempt.heard > SILENCE_NANOS) {
            lost(attempt, "it says nothing any more");
            return;
        }
        if (!attempt.priced) {
            tell(exchange.name() + " has sent no price of " + symbol + " yet; does it have this symbol?");
        }
        client.later(() -> watch(attempt), WATCH_SECONDS);
    }

    private synchronized void message(Attempt attempt, String text) {
        if (closed || attempt != current) {
            return;
        }
        Quote quote;
        try {
            quote = exchange.read(JSON.readTree(text));
        } catch (UnknownSymbolException e) {
            closed = true;
            attempt.abort();
            receiver.ended(exchange.name() + ": " + e.getMessage());
            return;
        } catch (JsonProcessingException | RuntimeException e) {
            lost(attempt, reason(e));
            return;
        }
        if (quote == null) {
            return;
        }
        attempt.priced = true;
        failures = 0;
        if (told) {
            told = false;
            receiver.problem(null);
        }
        if (last == null || last.bid() != quote.bid() || last.ask() != quote.ask()) { // not if only the amount is new
            last = quote;
            receiver.point(quote.time(), values.stream().map(name -> value(name, quote)).toList());
        }
    }

    private static Double value(String name, Quote quote) {
        return switch (name) {
            case "bid" -> quote.bid();
            case "ask" -> quote.ask();
            default -> (quote.bid() + quote.ask()) / 2;
        };
    }

    /** One connection; after it is lost there is a new one. */
    private final class Attempt implements WebSocket.Listener {

        private final StringBuilder text = new StringBuilder();
        private volatile WebSocket socket;
        private volatile long heard = System.nanoTime();
        private volatile boolean priced;

        private void abort() {
            WebSocket open = socket;
            if (open != null) {
                open.abort();
            }
        }

        @Override
        public void onOpen(WebSocket open) {
            socket = open;
            if (closed) {
                open.abort();
                return;
            }
            String subscription = exchange.subscription(symbol);
            if (subscription != null) {
                open.sendText(subscription, true);
            }
            open.request(1);
        }

        @Override
        public CompletionStage<?> onText(WebSocket open, CharSequence part, boolean complete) {
            heard = System.nanoTime();
            text.append(part);
            if (complete) {
                String whole = text.toString();
                text.setLength(0);
                message(this, whole);
            }
            open.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onPing(WebSocket open, ByteBuffer message) {
            heard = System.nanoTime();
            open.request(1);
            return null; // the JDK answers by itself
        }

        @Override
        public CompletionStage<?> onClose(WebSocket open, int code, String reason) {
            lost(this, "closed with " + code + (reason.isEmpty() ? "" : " " + reason));
            return null;
        }

        @Override
        public void onError(WebSocket open, Throwable error) {
            lost(this, reason(error));
        }
    }
}
