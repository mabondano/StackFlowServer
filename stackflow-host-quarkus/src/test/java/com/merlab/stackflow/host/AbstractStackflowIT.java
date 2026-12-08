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

import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.junit.jupiter.api.BeforeAll;

/**
 * Base class of the black-box integration tests (rule R5).
 *
 * <p>The tests talk HTTP to an application that is <b>already running</b> (NetBeans "Run" or
 * {@code mvn quarkus:dev} in {@code stackflow-host-quarkus}); they do not start a server. The target is the system property
 * {@code stackflow.baseUrl} (default {@value #DEFAULT_BASE_URL}), so the same tests can run against
 * any host. Run them with {@code mvn -Pit verify}.</p>
 *
 * <p>If the application does not answer, the tests fail with a clear message instead of being
 * skipped, so a missing server never looks like a green build.</p>
 */
public abstract class AbstractStackflowIT {

    public static final String DEFAULT_BASE_URL = "http://localhost:8090/stackflow";

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    protected static HttpClient http;
    protected static String baseUrl;

    @BeforeAll
    static void connect() {
        baseUrl = stripTrailingSlash(System.getProperty("stackflow.baseUrl", DEFAULT_BASE_URL));
        http = HttpClient.newBuilder()
                .connectTimeout(TIMEOUT)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        try {
            get("/");
        } catch (IOException e) {
            fail("StackFlowServer is not reachable at " + baseUrl
                    + " - start it first (NetBeans Run or mvn quarkus:dev) or set -Dstackflow.baseUrl. Cause: "
                    + e);
        }
    }

    /**
     * GET {@code baseUrl + path} and return the response with its body as text.
     *
     * @param headers optional request headers as name/value pairs, for example {@code "X-Correlation-Id", "it-1"}
     */
    protected static HttpResponse<String> get(String path, String... headers) throws IOException {
        return send("GET", path, headers);
    }

    /**
     * Send a request without body ({@code GET}, {@code DELETE}, ...) to {@code baseUrl + path} and return the
     * response with its body as text.
     *
     * @param headers optional request headers as name/value pairs
     */
    protected static HttpResponse<String> send(String method, String path, String... headers) throws IOException {
        return execute(HttpRequest.newBuilder(URI.create(baseUrl + path))
                .method(method, HttpRequest.BodyPublishers.noBody()), headers);
    }

    /**
     * Send a request with a JSON body ({@code POST}, {@code PUT}) to {@code baseUrl + path} (C2.3).
     *
     * @param json    the body, sent as {@code application/json}
     * @param headers optional request headers as name/value pairs
     */
    protected static HttpResponse<String> sendJson(String method, String path, String json, String... headers)
            throws IOException {
        return execute(HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(json)), headers);
    }

    private static HttpResponse<String> execute(HttpRequest.Builder builder, String... headers) throws IOException {
        builder.timeout(TIMEOUT);
        if (headers.length > 0) {
            builder.headers(headers);
        }
        HttpRequest request = builder.build();
        try {
            return http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("interrupted while calling " + request.uri(), e);
        }
    }

    private static String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
