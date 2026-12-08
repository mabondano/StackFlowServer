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

import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.container.PreMatching;
import jakarta.ws.rs.ext.Provider;
import java.util.logging.Logger;

/**
 * One INFO line per request in the logger {@value #LOGGER_NAME}: method, path, status, duration and
 * correlation id. Never bodies or headers, and sensitive query values are masked (see
 * {@link RequestLogLine}).
 *
 * <p>Runs right after {@link CorrelationIdFilter} for the request and right before it for the
 * response (response filters run in reverse priority order), so the correlation id is still set.</p>
 */
@Provider
@PreMatching
@Priority(Priorities.AUTHENTICATION - 50)
public class RequestLoggingFilter implements ContainerRequestFilter, ContainerResponseFilter {

    /** Name of the logger; its level can be set in {@code application.properties}. */
    public static final String LOGGER_NAME = "com.merlab.stackflow.request";

    private static final Logger LOG = Logger.getLogger(LOGGER_NAME);
    private static final String START = RequestLoggingFilter.class.getName() + ".start";

    @Override
    public void filter(ContainerRequestContext request) {
        request.setProperty(START, System.nanoTime());
    }

    @Override
    public void filter(ContainerRequestContext request, ContainerResponseContext response) {
        Object start = request.getProperty(START);
        long durationMs = start instanceof Long nanos ? (System.nanoTime() - nanos) / 1_000_000 : -1;
        LOG.info(RequestLogLine.format(
                request.getMethod(),
                request.getUriInfo().getRequestUri().getRawPath(),
                request.getUriInfo().getRequestUri().getRawQuery(),
                response.getStatus(),
                durationMs,
                request.getHeaderString(CorrelationIds.HEADER)));
    }
}
