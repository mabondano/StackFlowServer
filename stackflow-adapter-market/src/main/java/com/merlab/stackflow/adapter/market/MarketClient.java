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

import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;

/** The connections to the internet and the clock for trying again. Nothing starts before the first stream needs it. */
@ApplicationScoped
public class MarketClient {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);

    private final ExecutorService threads = Executors.newCachedThreadPool(named("market-"));
    private final ScheduledExecutorService clock = Executors.newSingleThreadScheduledExecutor(named("market-clock-"));
    private HttpClient http;

    /** Their class loader is the one of the server, because they also write to the database. */
    private static ThreadFactory named(String name) {
        return task -> {
            Thread thread = new Thread(task);
            thread.setName(name + thread.threadId());
            thread.setDaemon(true);
            thread.setContextClassLoader(MarketClient.class.getClassLoader());
            return thread;
        };
    }

    CompletableFuture<WebSocket> connect(URI uri, WebSocket.Listener listener) {
        return http().newWebSocketBuilder().connectTimeout(CONNECT_TIMEOUT).buildAsync(uri, listener);
    }

    void later(Runnable task, long seconds) {
        if (!clock.isShutdown()) {
            clock.schedule(task, seconds, TimeUnit.SECONDS);
        }
    }

    private synchronized HttpClient http() {
        if (http == null) {
            HttpClient.Builder builder = HttpClient.newBuilder().executor(threads).connectTimeout(CONNECT_TIMEOUT);
            if (System.getProperty("os.name", "").startsWith("Windows")) {
                builder.sslContext(windowsCertificates());
            }
            http = builder.build();
        }
        return http;
    }

    /** The certificates that Windows trusts, as a browser does; the list of the JDK does not know those of a company. */
    private static SSLContext windowsCertificates() {
        try {
            KeyStore store = KeyStore.getInstance("Windows-ROOT");
            store.load(null, null);
            TrustManagerFactory trust = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            trust.init(store);
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, trust.getTrustManagers(), null);
            return context;
        } catch (GeneralSecurityException | IOException e) {
            throw new IllegalStateException("The certificates of Windows cannot be read", e);
        }
    }

    @PreDestroy
    void end() {
        clock.shutdownNow();
        threads.shutdownNow();
    }
}
