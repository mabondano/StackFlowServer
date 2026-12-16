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
import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.config.ConfigProvider;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.net.URI;
import java.util.Locale;

/**
 * The best prices of Binance, for crypto and EUR/USDT; public, without an account. Binance sends no time with them, so the
 * time is the one of their arrival, and it does not say that it has no such symbol.
 */
@Singleton
public class BinanceSource extends ExchangeSource {

    private final ConfigProvider config;

    @Inject
    public BinanceSource(MarketClient client, ConfigProvider config) {
        super(client);
        this.config = config;
    }

    @Override
    public String type() {
        return "BINANCE";
    }

    @Override
    public String name() {
        return "Binance";
    }

    @Override
    public URI uri(String symbol) {
        return URI.create(config.get(ConfigKeys.STREAM_BINANCE_URL).strip() + "/"
                + symbol.replace("/", "").toLowerCase(Locale.ROOT) + "@bookTicker");
    }

    @Override
    public String subscription(String symbol) {
        return null;
    }

    @Override
    public Quote read(JsonNode message) {
        if (!message.has("b") || !message.has("a")) {
            return null;
        }
        return new Quote(System.currentTimeMillis(), Double.parseDouble(message.get("b").asText()),
                Double.parseDouble(message.get("a").asText()));
    }
}
