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
package com.merlab.stackflow.host;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.ServerEndpoint;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/** Speaks like Kraken, so the tests need no internet (I4.3). Its first connection breaks after two prices. */
@ApplicationScoped
@ServerEndpoint("/test/exchange")
public class FakeExchange {

    static final Queue<Session> CLIENTS = new ConcurrentLinkedQueue<>();

    @OnOpen
    public void onOpen(Session client) {
        CLIENTS.add(client);
    }

    @OnMessage
    public void onMessage(Session client, String text) {
        if (text.contains("FOO/BAR")) {
            client.getAsyncRemote().sendText("{\"method\":\"subscribe\",\"success\":false,"
                    + "\"error\":\"Currency pair not supported FOO/BAR\"}");
        } else {
            client.getAsyncRemote().sendText("{\"method\":\"subscribe\",\"success\":true}");
        }
    }

    static void price(Session client, double bid, double ask, int second) {
        client.getAsyncRemote().sendText("{\"channel\":\"ticker\",\"type\":\"update\",\"data\":[{\"bid\":" + bid
                + ",\"ask\":" + ask + ",\"timestamp\":\"2026-12-16T12:00:0" + second + ".000001Z\"}]}");
    }
}
