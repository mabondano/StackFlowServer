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
package com.merlab.stackflow.adapter.jakarta.auth;

import com.merlab.stackflow.adapter.jakarta.error.ErrorDTOFactory;
import com.merlab.stackflow.adapter.jakarta.filter.CorrelationIds;
import com.merlab.stackflow.domain.error.ErrorCode;
import com.merlab.stackflow.security.AuthServiceBean;
import com.merlab.stackflow.security.JwtService;
import com.merlab.stackflow.security.TokenClaims;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.PreMatching;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import java.util.List;
import java.util.Optional;

/**
 * Login check of every request (C3.3, DISENO_CLASES_REST §4.5, Revisión 3 §14): a valid
 * {@code Authorization: Bearer <token>} puts user and roles into the {@link TokenSecurityContext}; without one the
 * request ends here with 401 {@code UNAUTHORIZED} as {@code ErrorDTO} and {@code WWW-Authenticate: Bearer}.
 * Public requests ({@link AuthRules}) pass without token. API keys ({@code X-API-Key}) come in C3.5.
 *
 * <p>{@code @PreMatching}, so {@code @RolesAllowed} (C3.4) sees the context; it runs after
 * {@code CorrelationIdFilter}, request logging and CORS (a preflight is answered before, without token).
 * The user name and roles are taken from the signed token, without a database call.</p>
 */
@Provider
@PreMatching
@Priority(Priorities.AUTHENTICATION)
public class AuthFilter implements ContainerRequestFilter {

    private final JwtService jwt;
    private final ErrorDTOFactory errors;

    @Inject
    public AuthFilter(JwtService jwt, ErrorDTOFactory errors) {
        this.jwt = jwt;
        this.errors = errors;
    }

    @Override
    public void filter(ContainerRequestContext request) {
        if (AuthRules.isPublic(request.getMethod(), request.getUriInfo().getRequestUri().getRawPath())) {
            return;
        }
        String token = AuthMapper.bearerToken(request.getHeaderString(HttpHeaders.AUTHORIZATION));
        Optional<TokenClaims> claims = token == null ? Optional.empty() : jwt.verify(token);
        if (claims.isPresent()) {
            request.setSecurityContext(new TokenSecurityContext(claims.get(),
                    request.getSecurityContext() != null && request.getSecurityContext().isSecure()));
            return;
        }
        String correlationId = request.getHeaderString(CorrelationIds.HEADER);
        request.abortWith(Response.status(Response.Status.UNAUTHORIZED)
                .type(MediaType.APPLICATION_JSON_TYPE)
                .header(HttpHeaders.WWW_AUTHENTICATE, TokenSecurityContext.BEARER)
                .entity(errors.of(ErrorCode.UNAUTHORIZED, AuthServiceBean.TOKEN_INVALID, List.of(), correlationId))
                .build());
    }
}
