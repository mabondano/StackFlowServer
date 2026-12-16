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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.adapter.market.Exchange.Quote;
import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.config.ConfigProvider;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** {@link KrakenSource} and {@link BinanceSource} (I4.3) with messages recorded on 16.12.2026; no internet. */
class ExchangeSourceTest {

    private static final ConfigProvider STANDARD = new ConfigProvider() {

        @Override
        public Optional<String> find(String key) {
            return ConfigKeys.defaultValue(key);
        }

        @Override
        public String get(String key) {
            return find(key).orElseThrow();
        }
    };

    private final MarketClient client = new MarketClient();
    private final KrakenSource kraken = new KrakenSource(client, STANDARD);
    private final BinanceSource binance = new BinanceSource(client, STANDARD);

    private static JsonNode json(String text) throws Exception {
        return new ObjectMapper().readTree(text);
    }

    @Test
    void krakenSpeaksWebSocketV2() throws Exception {
        assertEquals("wss://ws.kraken.com/v2", kraken.uri("EUR/USD").toString());
        assertEquals("EUR/USD", json(kraken.subscription("EUR/USD")).path("params").path("symbol").path(0).asText());
        assertEquals(new Quote(1797382825250L, 1.07587, 1.07589), kraken.read(json("""
                {"channel":"ticker","type":"update","data":[{"symbol":"EUR/USD","bid":1.07587,"bid_qty":2944.43751316,
                 "ask":1.07589,"ask_qty":91.76352961,"last":1.07587,"timestamp":"2026-12-16T01:00:25.250277Z"}]}""")));
        assertNull(kraken.read(json("{\"channel\":\"heartbeat\"}")));
        assertNull(kraken.read(json("{\"channel\":\"status\",\"type\":\"update\",\"data\":[{\"system\":\"online\"}]}")));
        assertNull(kraken.read(json("{\"method\":\"subscribe\",\"result\":{\"channel\":\"ticker\"},\"success\":true}")));
        assertThrows(Exchange.UnknownSymbolException.class, () -> kraken.read(json(
                "{\"error\":\"Currency pair not supported FOO/BAR\",\"method\":\"subscribe\",\"success\":false}")));
        assertThrows(IllegalStateException.class,
                () -> kraken.read(json("{\"error\":\"Try later\",\"method\":\"subscribe\",\"success\":false}")));
    }

    @Test
    void binanceHasTheSymbolInTheAddress() throws Exception {
        assertEquals("wss://data-stream.binance.vision/ws/eurusdt@bookTicker", binance.uri("EUR/USDT").toString());
        assertNull(binance.subscription("EUR/USDT"));
        Quote quote = binance.read(json("""
                {"u":789034849,"s":"EURUSDT","b":"1.07740000","B":"46365.40000000","a":"1.07750000","A":"14602.6"}"""));
        assertEquals(List.of(1.0774, 1.0775), List.of(quote.bid(), quote.ask()));
        assertNull(binance.read(json("{\"result\":null,\"id\":1}")));
    }

    @Test
    void wrongSettingsAreNamed() {
        assertDoesNotThrow(() -> kraken.check("ada", Map.of("symbol", "eur/usd", "values", List.of("bid", "ask")), true));
        assertEquals("source.symbol", wrong(Map.of()));
        assertEquals("source.symbol", wrong(Map.of("symbol", "EURUSD")));
        assertEquals("source.symbol", wrong(Map.of("symbol", "EUR/USD\"]}")));
        assertEquals("source.values", wrong(Map.of("symbol", "EUR/USD", "values", List.of("close"))));
        assertEquals("source.values", wrong(Map.of("symbol", "EUR/USD", "values", List.of())));
        assertEquals("source.fileId", wrong(Map.of("symbol", "EUR/USD", "fileId", 7)));
    }

    private String wrong(Map<String, Object> settings) {
        return assertThrows(ValidationFailedException.class, () -> kraken.check("ada", settings, false)).details().get(0)
                .field();
    }
}
