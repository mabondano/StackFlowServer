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

import com.merlab.stackflow.adapter.jakarta.auth.AuthFilter;
import com.merlab.stackflow.security.ApiKeyService;
import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.infrastructure.Infrastructure;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Response;
import org.jboss.resteasy.reactive.server.ServerRequestFilter;

/**
 * Looks up the API key of a request (C3.5) right before the {@link AuthFilter}, which decides. Quarkus runs
 * {@code @PreMatching} filters on the network (IO) thread, where the database must not be used; so the lookup moves to a
 * worker thread. Requests without a key are not delayed.
 */
public class ApiKeyLookupFilter {

    private final ApiKeyService keys;

    @Inject
    public ApiKeyLookupFilter(ApiKeyService keys) {
        this.keys = keys;
    }

    /** Never answers the request itself ({@code null} = go on). */
    @ServerRequestFilter(preMatching = true, priority = Priorities.AUTHENTICATION - 1)
    public Uni<Response> lookUp(ContainerRequestContext request) {
        String key = AuthFilter.keyToCheck(request);
        if (key == null) {
            return Uni.createFrom().nullItem();
        }
        return Uni.createFrom().item(() -> keys.authenticate(key))
                .runSubscriptionOn(Infrastructure.getDefaultWorkerPool())
                .invoke(owner -> request.setProperty(AuthFilter.KEY_OWNER, owner))
                .replaceWith((Response) null);
    }
}
