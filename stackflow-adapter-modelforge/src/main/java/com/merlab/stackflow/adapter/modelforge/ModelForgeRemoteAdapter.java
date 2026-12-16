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
package com.merlab.stackflow.adapter.modelforge;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.error.EngineNotInstalledException;
import com.merlab.stackflow.domain.error.EngineUnavailableException;
import com.merlab.stackflow.domain.error.StackflowException;
import com.merlab.stackflow.domain.error.UpstreamTimeoutException;
import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.domain.ml.ForgeModel;
import com.merlab.stackflow.domain.ml.ForgeStatus;
import com.merlab.stackflow.ports.ModelForgePort;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * {@link ModelForgePort} over HTTP (H3.3, {@code design/MODELFORGE_API.md}): {@code GET /health} and {@code GET /models}
 * of the Mac mini. Without an address in the configuration, ModelForge counts as not installed.
 *
 * <p>No message contains the address or the key.</p>
 */
public class ModelForgeRemoteAdapter implements ModelForgePort {

    /** {@code /health/ready} is called often; a Mac mini that is off must not slow down every call. */
    static final Duration HEALTH_AGE = Duration.ofSeconds(30);

    private static final ObjectMapper JSON = new ObjectMapper();

    private final Supplier<Optional<String>> url;
    private final Supplier<Optional<String>> apiKey;
    private final Duration timeout;
    private final HttpClient http;

    private volatile ForgeStatus last;

    /**
     * @param url     address of ModelForge, read at each call, so that a change works at once
     * @param apiKey  key for the header {@code X-API-Key}; optional
     * @param timeout longest time for connecting, and for the answer
     */
    public ModelForgeRemoteAdapter(Supplier<Optional<String>> url, Supplier<Optional<String>> apiKey, Duration timeout) {
        this.url = url;
        this.apiKey = apiKey;
        this.timeout = timeout;
        this.http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(timeout).build();
    }

    @Override
    public ForgeStatus status() {
        ForgeStatus status = ask();
        last = status;
        return status;
    }

    private ForgeStatus ask() {
        if (url.get().isEmpty()) {
            return ForgeStatus.notInstalled(ConfigKeys.MODELFORGE_URL + " is not set");
        }
        try {
            JsonNode health = read("/health");
            if (!"UP".equals(health.path("status").asText())) {
                return new ForgeStatus(true, false, null, "ModelForge answers, but it is not UP", Instant.now());
            }
            return new ForgeStatus(true, true, ModelCards.text(health, "version"), null, Instant.now());
        } catch (StackflowException e) {
            return new ForgeStatus(true, false, null, e.getMessage(), Instant.now());
        }
    }

    @Override
    public List<ForgeModel> models() {
        JsonNode cards = read("/models");
        if (!cards.isArray()) {
            throw unavailable("ModelForge did not send a list of models", null);
        }
        List<ForgeModel> models = new ArrayList<>();
        for (JsonNode card : cards) {
            try {
                models.add(ModelCards.read(card));
            } catch (IllegalArgumentException e) {
                throw unavailable("Model " + (models.size() + 1) + " of ModelForge cannot be read: " + e.getMessage(), e);
            }
        }
        return List.copyOf(models);
    }

    @Override
    public EngineHealth health() {
        ForgeStatus known = last;
        boolean installed = url.get().isPresent();
        if (known == null || known.installed() != installed
                || known.checkedAt().isBefore(Instant.now().minus(HEALTH_AGE))) {
            known = status();
        }
        HealthState state = !known.installed() ? HealthState.NOT_INSTALLED
                : known.reachable() ? HealthState.UP : HealthState.DOWN;
        return EngineHealth.of(ENGINE, state);
    }

    private JsonNode read(String path) {
        HttpResponse<String> answer;
        try {
            answer = http.send(request(path), HttpResponse.BodyHandlers.ofString());
        } catch (HttpConnectTimeoutException e) {
            throw unavailable("ModelForge cannot be reached", e);
        } catch (HttpTimeoutException e) {
            throw new UpstreamTimeoutException(ENGINE, "ModelForge did not answer in time", e);
        } catch (IOException e) {
            throw unavailable("ModelForge cannot be reached", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw unavailable("The call to ModelForge was interrupted", e);
        }
        if (answer.statusCode() == 401 || answer.statusCode() == 403) {
            throw unavailable("ModelForge does not accept the key in " + ConfigKeys.MODELFORGE_API_KEY, null);
        }
        if (answer.statusCode() != 200) {
            throw unavailable("ModelForge answered with HTTP " + answer.statusCode(), null);
        }
        try {
            return JSON.readTree(answer.body());
        } catch (JsonProcessingException e) {
            throw unavailable("ModelForge did not send JSON", e);
        }
    }

    private HttpRequest request(String path) {
        String base = url.get().orElseThrow(() -> new EngineNotInstalledException(ENGINE)).strip();
        try {
            HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base.replaceAll("/+$", "") + path))
                    .timeout(timeout).header("Accept", "application/json");
            apiKey.get().ifPresent(key -> request.header("X-API-Key", key.strip()));
            return request.build();
        } catch (IllegalArgumentException e) {
            // Without the cause: its text would contain the address or the key
            throw unavailable(ConfigKeys.MODELFORGE_URL + " or " + ConfigKeys.MODELFORGE_API_KEY + " is not valid", null);
        }
    }

    private static EngineUnavailableException unavailable(String message, Throwable cause) {
        return new EngineUnavailableException(ENGINE, message, cause);
    }
}
