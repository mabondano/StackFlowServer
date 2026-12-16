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
import java.time.Instant;

/** The best prices of Kraken, for currencies such as EUR/USD and for crypto; public, without an account. */
@Singleton
public class KrakenSource extends ExchangeSource {

    private final ConfigProvider config;

    @Inject
    public KrakenSource(MarketClient client, ConfigProvider config) {
        super(client);
        this.config = config;
    }

    @Override
    public String type() {
        return "KRAKEN";
    }

    @Override
    public String name() {
        return "Kraken";
    }

    @Override
    public URI uri(String symbol) {
        return URI.create(config.get(ConfigKeys.STREAM_KRAKEN_URL).strip());
    }

    @Override
    public String subscription(String symbol) {
        return "{\"method\":\"subscribe\",\"params\":{\"channel\":\"ticker\",\"symbol\":[\"" + symbol
                + "\"],\"event_trigger\":\"bbo\"}}";
    }

    @Override
    public Quote read(JsonNode message) {
        if (message.has("success") && !message.get("success").asBoolean()) {
            String error = message.path("error").asText("refused");
            if (error.contains("pair")) {
                throw new UnknownSymbolException(error);
            }
            throw new IllegalStateException(error);
        }
        JsonNode price = message.path("data").path(0);
        if (!"ticker".equals(message.path("channel").asText()) || !price.path("bid").isNumber()
                || !price.path("ask").isNumber()) {
            return null;
        }
        return new Quote(Instant.parse(price.path("timestamp").asText()).toEpochMilli(), price.get("bid").asDouble(),
                price.get("ask").asDouble());
    }
}
