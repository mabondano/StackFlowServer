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

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.ports.StreamSourcePort;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** What all exchanges have in common: the settings {@code symbol} and {@code values}. */
abstract class ExchangeSource implements StreamSourcePort, Exchange {

    private static final String SYMBOL = "symbol";
    private static final String VALUES = "values";
    private static final Pattern SYMBOL_PATTERN = Pattern.compile("[A-Z0-9.]{1,20}/[A-Z0-9.]{1,20}");

    private final MarketClient client;

    ExchangeSource(MarketClient client) {
        this.client = client;
    }

    @Override
    public void check(String username, Map<String, Object> settings, boolean timed) {
        settings.keySet().stream().filter(name -> !Set.of(SYMBOL, VALUES).contains(name)).findFirst().ifPresent(name -> {
            throw invalid(name, "unknown setting");
        });
        if (!(settings.get(SYMBOL) instanceof String) || !SYMBOL_PATTERN.matcher(symbol(settings)).matches()) {
            throw invalid(SYMBOL, "must be two names such as EUR/USD");
        }
        Object values = settings.get(VALUES);
        if (values != null && (!(values instanceof Collection<?> names) || names.isEmpty()
                || !Set.of("bid", "ask", "mid").containsAll(names))) {
            throw invalid(VALUES, "must be a list of bid, ask or mid");
        }
    }

    @Override
    public Connection open(String username, Map<String, Object> settings, Receiver receiver) {
        List<String> values = settings.get(VALUES) instanceof Collection<?> names
                ? names.stream().map(String::valueOf).toList() : List.of("mid");
        ExchangeFeed feed = new ExchangeFeed(this, symbol(settings), values, client, receiver);
        feed.connect();
        return feed;
    }

    private static String symbol(Map<String, Object> settings) {
        return String.valueOf(settings.get(SYMBOL)).strip().toUpperCase(Locale.ROOT);
    }

    private static ValidationFailedException invalid(String name, String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail("source." + name, message)));
    }
}
