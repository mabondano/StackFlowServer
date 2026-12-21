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
package com.merlab.stackflow.adapter.jakarta.filter;

import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.config.ConfigProvider;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.container.PreMatching;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import java.util.Map;

/**
 * CORS for browser clients such as FlowScope (rules in {@link CorsPolicy}, R8).
 *
 * <ul>
 *   <li>A preflight ({@code OPTIONS} with {@code Access-Control-Request-Method}) is answered here with
 *       204, before authentication, because the browser sends no token with it. The CORS headers are
 *       added only for an allowed origin; without them the browser blocks the call.</li>
 *   <li>Every other response to an allowed origin gets {@code Access-Control-Allow-Origin} and exposes
 *       {@code X-Correlation-Id} and {@code Location}.</li>
 * </ul>
 *
 * <p>Order: after {@link CorrelationIdFilter} and {@link RequestLoggingFilter}, so a preflight also has
 * a correlation id and a log line; before authentication.</p>
 */
@Provider
@PreMatching
@Priority(Priorities.AUTHENTICATION - 25)
public class CorsFilter implements ContainerRequestFilter, ContainerResponseFilter {

    static final String ORIGIN = "Origin";
    static final String REQUEST_METHOD = "Access-Control-Request-Method";

    private final ConfigProvider config;

    @Inject
    public CorsFilter(ConfigProvider config) {
        this.config = config;
    }

    /** Read for every request, so a changed setting works without a restart. */
    private CorsPolicy policy() {
        return CorsPolicy.of(config.get(ConfigKeys.CORS_ORIGINS));
    }

    @Override
    public void filter(ContainerRequestContext request) {
        if (CorsPolicy.isPreflight(request.getMethod(), request.getHeaderString(REQUEST_METHOD))) {
            Response.ResponseBuilder answer = Response.noContent();
            policy().preflightHeaders(request.getHeaderString(ORIGIN)).forEach(answer::header);
            request.abortWith(answer.build());
        }
    }

    @Override
    public void filter(ContainerRequestContext request, ContainerResponseContext response) {
        if (CorsPolicy.isPreflight(request.getMethod(), request.getHeaderString(REQUEST_METHOD))) {
            return; // headers already set by the preflight answer
        }
        Map<String, String> headers = policy().responseHeaders(request.getHeaderString(ORIGIN));
        headers.forEach((name, value) -> {
            if ("Vary".equals(name)) {
                response.getHeaders().add(name, value); // keep other Vary values
            } else {
                response.getHeaders().putSingle(name, value);
            }
        });
    }
}
