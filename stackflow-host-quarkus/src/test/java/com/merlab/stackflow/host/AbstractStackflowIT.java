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
import java.io.Reader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
 *
 * <p>Login (C3.3): {@link #get}, {@link #send} and {@link #sendJson} send {@code Authorization: Bearer <token>}.
 * The token comes from {@code POST /auth/login} with the IT account {@value #USERNAME_KEY} /
 * {@value #PASSWORD_KEY}, read from system properties or from {@value #LOCAL_CONFIG} (never in git; decided by the
 * user on 08.12.2026). The account is a normal user with role ADMIN, created once by the user. Calls that must go
 * without login use {@link #getAnonymous} and {@link #sendJsonAnonymous}.</p>
 */
public abstract class AbstractStackflowIT {

    public static final String DEFAULT_BASE_URL = "http://localhost:8090/stackflow";

    /** Name of the IT account. */
    public static final String USERNAME_KEY = "stackflow.it.username";

    /** Password of the IT account. */
    public static final String PASSWORD_KEY = "stackflow.it.password";

    /** Local configuration, relative to {@code stackflow-host-quarkus} (where Maven runs the ITs). */
    public static final String LOCAL_CONFIG = "../config/stackflow.local.properties";

    /** The server holds a question to a model for up to two minutes. */
    private static final Duration TIMEOUT = Duration.ofSeconds(130);
    private static final String AUTHORIZATION = "Authorization";
    private static final Pattern TOKEN = Pattern.compile("\"token\"\\s*:\\s*\"([^\"]+)\"");

    private static String token;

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
            getAnonymous("/");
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
                .method(method, HttpRequest.BodyPublishers.noBody()), true, headers);
    }

    /** GET without login (C3.3). */
    protected static HttpResponse<String> getAnonymous(String path, String... headers) throws IOException {
        return execute(HttpRequest.newBuilder(URI.create(baseUrl + path)).GET(), false, headers);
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
                .method(method, HttpRequest.BodyPublishers.ofString(json)), true, headers);
    }

    /** A request with a JSON body, without login (C3.3), for example {@code POST /auth/login}. */
    protected static HttpResponse<String> sendJsonAnonymous(String method, String path, String json,
            String... headers) throws IOException {
        return execute(HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(json)), false, headers);
    }

    /** The token of the IT account; logs in on first use. */
    protected static synchronized String token() throws IOException {
        if (token == null) {
            Properties local = localConfig();
            String user = System.getProperty(USERNAME_KEY, local.getProperty(USERNAME_KEY));
            String password = System.getProperty(PASSWORD_KEY, local.getProperty(PASSWORD_KEY));
            if (user == null || user.isBlank() || password == null || password.isBlank()) {
                fail("The ITs need an account: put " + USERNAME_KEY + " and " + PASSWORD_KEY + " into "
                        + "config/stackflow.local.properties (a user with role ADMIN, see the README)");
            }
            HttpResponse<String> login = sendJsonAnonymous("POST", "/api/v1/auth/login",
                    "{\"username\":\"" + json(user) + "\",\"password\":\"" + json(password) + "\"}");
            Matcher found = TOKEN.matcher(login.body());
            if (login.statusCode() != 200 || !found.find()) {
                fail("Login of the IT account '" + user + "' failed with " + login.statusCode()
                        + " - check " + USERNAME_KEY + " and " + PASSWORD_KEY + " in config/stackflow.local.properties");
            }
            token = found.group(1);
        }
        return token;
    }

    /** {@value #LOCAL_CONFIG}; its values are secret. */
    static Properties localConfig() throws IOException {
        Properties properties = new Properties();
        Path file = Path.of(LOCAL_CONFIG);
        if (Files.isRegularFile(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                properties.load(reader);
            }
        }
        return properties;
    }

    private static String json(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static HttpResponse<String> execute(HttpRequest.Builder builder, boolean login, String... headers)
            throws IOException {
        builder.timeout(TIMEOUT);
        boolean ownAuthorization = false;
        for (int i = 0; i < headers.length; i += 2) {
            ownAuthorization |= AUTHORIZATION.equalsIgnoreCase(headers[i]);
        }
        if (login && !ownAuthorization) {
            builder.header(AUTHORIZATION, "Bearer " + token());
        }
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
