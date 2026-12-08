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
import org.slf4j.MDC;

/**
 * First filter of every request (DISENO_CLASES_REST §4.5): gives it an {@code X-Correlation-Id},
 * puts the id in the logging MDC and sends it back in the response, also for errors.
 *
 * <p>{@code @PreMatching}, so it runs even for paths that do not exist (404). The resolved id is
 * written back into the request header, so the exception mappers put the same id into the
 * {@code ErrorDTO}. The choice of the id is in {@link CorrelationIds} (R8).</p>
 */
@Provider
@PreMatching
@Priority(Priorities.AUTHENTICATION - 100)
public class CorrelationIdFilter implements ContainerRequestFilter, ContainerResponseFilter {

    @Override
    public void filter(ContainerRequestContext request) {
        String id = CorrelationIds.resolve(request.getHeaderString(CorrelationIds.HEADER));
        request.getHeaders().putSingle(CorrelationIds.HEADER, id);
        MDC.put(CorrelationIds.MDC_KEY, id);
    }

    @Override
    public void filter(ContainerRequestContext request, ContainerResponseContext response) {
        String id = request.getHeaderString(CorrelationIds.HEADER);
        if (id != null) {
            response.getHeaders().putSingle(CorrelationIds.HEADER, id);
        }
        MDC.remove(CorrelationIds.MDC_KEY);
    }
}
