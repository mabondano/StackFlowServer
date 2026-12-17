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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.adapter.jakarta.auth.AuthFilter;
import com.merlab.stackflow.adapter.jakarta.auth.SocketLogin;
import com.merlab.stackflow.adapter.jakarta.auth.TokenSecurityContext;
import com.merlab.stackflow.adapter.jakarta.error.ErrorDTOFactory;
import com.merlab.stackflow.adapter.jakarta.filter.CorrelationIds;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.domain.error.ErrorCode;
import com.merlab.stackflow.security.ApiKeyService;
import com.merlab.stackflow.security.ApiKeyServiceBean;
import com.merlab.stackflow.security.AuthServiceBean;
import com.merlab.stackflow.security.JwtService;
import com.merlab.stackflow.security.TokenClaims;
import com.merlab.stackflow.storage.entity.Users;
import io.quarkus.arc.Arc;
import io.quarkus.arc.ManagedContext;
import io.quarkus.security.runtime.QuarkusPrincipal;
import io.quarkus.security.runtime.QuarkusSecurityIdentity;
import io.quarkus.vertx.http.runtime.filters.Filters;
import io.quarkus.vertx.http.runtime.security.QuarkusHttpUser;
import io.vertx.ext.web.RoutingContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Login check of what is not in the REST API, which is all the {@code AuthFilter} sees: every WebSocket handshake (D5.1),
 * {@code /stackflow/ws/...}, and the numbers for Prometheus (K1.1), which only an ADMIN may read. Without a valid token or
 * API key the answer is 401, as in the API, and no connection is opened.
 *
 * <p>The endpoints find the user in {@code Session.getUserPrincipal()}. The usual place for such data, the properties of
 * the endpoint configuration, is shared by all connections in Quarkus: two clients that connect at the same moment could
 * get each other's user.</p>
 */
@ApplicationScoped
public class RouteLoginFilter {

    private static final Logger LOG = Logger.getLogger(RouteLoginFilter.class.getName());
    private static final String PATHS = ApiPaths.CONTEXT_ROOT + "/ws/";

    private static final String METRICS = ApiPaths.CONTEXT_ROOT + "/q/metrics";

    /** Higher runs first: Quarkus opens the connections with priority 100, so this must be more. */
    private static final int PRIORITY = 150;

    private record Login(String username, boolean admin) {

        static Login of(TokenClaims token) {
            return new Login(token.username(), token.roles().contains(Roles.ADMIN));
        }

        static Login of(Users owner) {
            return new Login(owner.getUsername(),
                    owner.getRolesList().stream().anyMatch(role -> Roles.ADMIN.equals(role.getName())));
        }
    }

    private final JwtService jwt;
    private final ApiKeyService keys;
    private final ErrorDTOFactory errors;
    private final ObjectMapper json;

    @Inject
    public RouteLoginFilter(JwtService jwt, ApiKeyService keys, ErrorDTOFactory errors, ObjectMapper json) {
        this.jwt = jwt;
        this.keys = keys;
        this.errors = errors;
        this.json = json;
    }

    void register(@Observes Filters filters) {
        filters.register(this::check, PRIORITY);
    }

    private void check(RoutingContext request) {
        String path = request.normalizedPath();
        if (!path.startsWith(PATHS) && !path.startsWith(METRICS)) {
            request.next();
            return;
        }
        String authorization = request.request().getHeader("Authorization");
        String key = request.request().getHeader(AuthFilter.API_KEY_HEADER);
        if (key == null || authorization != null) { // a login wins over a key, as in the AuthFilter
            String token = SocketLogin.token(authorization, request.request().getHeader("Sec-WebSocket-Protocol"));
            decide(request, token == null ? null : jwt.verify(token).map(Login::of).orElse(null),
                    AuthServiceBean.TOKEN_INVALID);
            return;
        }
        // the key is looked up in the database, which a network thread must not wait for
        request.vertx().executeBlocking(() -> ownerOf(key.trim()), false).onComplete(found -> {
            if (found.succeeded()) {
                decide(request, found.result(), ApiKeyServiceBean.KEY_INVALID);
            } else {
                LOG.log(Level.SEVERE, "An API key could not be checked", found.cause());
                answer(request, ErrorCode.INTERNAL_ERROR, "Unexpected error. The server log has the cause.");
            }
        });
    }

    private Login ownerOf(String key) {
        ManagedContext context = Arc.container().requestContext();
        boolean mine = !context.isActive();
        if (mine) {
            context.activate();
        }
        try {
            return keys.authenticate(key).map(Login::of).orElse(null);
        } finally {
            if (mine) {
                context.terminate();
            }
        }
    }

    private void decide(RoutingContext request, Login user, String refusal) {
        if (user == null) {
            answer(request, ErrorCode.UNAUTHORIZED, refusal);
            return;
        }
        if (request.normalizedPath().startsWith(METRICS) && !user.admin()) {
            answer(request, ErrorCode.FORBIDDEN, ForbiddenExceptionMapper.MESSAGE);
            return;
        }
        request.setUser(new QuarkusHttpUser(
                QuarkusSecurityIdentity.builder().setPrincipal(new QuarkusPrincipal(user.username())).build()));
        request.next();
    }

    private void answer(RoutingContext request, ErrorCode code, String message) {
        String correlationId = CorrelationIds.resolve(request.request().getHeader(CorrelationIds.HEADER));
        String body;
        try {
            body = json.writeValueAsString(errors.of(code, message, List.of(), correlationId));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
        if (code == ErrorCode.UNAUTHORIZED) {
            request.response().putHeader("WWW-Authenticate", TokenSecurityContext.BEARER);
        }
        request.response().setStatusCode(code.httpStatus())
                .putHeader("Content-Type", "application/json")
                .putHeader(CorrelationIds.HEADER, correlationId)
                .end(body);
    }
}
