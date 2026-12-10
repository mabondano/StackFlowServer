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
import com.merlab.stackflow.security.ApiKeyService;
import com.merlab.stackflow.security.ApiKeyServiceBean;
import com.merlab.stackflow.security.AuthServiceBean;
import com.merlab.stackflow.security.JwtService;
import com.merlab.stackflow.security.TokenClaims;
import com.merlab.stackflow.storage.entity.Roles;
import com.merlab.stackflow.storage.entity.Users;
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
 * Public requests ({@link AuthRules}) pass without token. A program sends
 * {@code X-API-Key: <secret>} instead (C3.5) and acts as the owner of the key.
 *
 * <p>{@code @PreMatching}, so {@code @RolesAllowed} (C3.4) sees the context; it runs after
 * {@code CorrelationIdFilter}, request logging and CORS (a preflight is answered before, without token).
 * With a token, the user name and roles are taken from it without a database call; a key is looked up
 * in the database.</p>
 */
@Provider
@PreMatching
@Priority(Priorities.AUTHENTICATION)
public class AuthFilter implements ContainerRequestFilter {

    /** Header of an API key (C3.5). */
    public static final String API_KEY_HEADER = "X-API-Key";

    /**
     * Request property with the {@code Optional<Users>} of the key. A host that runs filters on a thread that must not
     * wait for the database (Quarkus) looks the key up before this filter and puts the result here.
     */
    public static final String KEY_OWNER = "stackflow.apiKeyOwner";

    private final JwtService jwt;
    private final ApiKeyService keys;
    private final ErrorDTOFactory errors;

    @Inject
    public AuthFilter(JwtService jwt, ApiKeyService keys, ErrorDTOFactory errors) {
        this.jwt = jwt;
        this.keys = keys;
        this.errors = errors;
    }

    @Override
    public void filter(ContainerRequestContext request) {
        if (AuthRules.isPublic(request.getMethod(), request.getUriInfo().getRequestUri().getRawPath())) {
            return;
        }
        boolean secure = request.getSecurityContext() != null && request.getSecurityContext().isSecure();
        String key = keyToCheck(request);
        boolean useKey = key != null;
        Optional<TokenSecurityContext> identity = useKey
                ? ownerOf(request, key).map(owner -> forOwner(owner, secure))
                : fromToken(request.getHeaderString(HttpHeaders.AUTHORIZATION), secure);
        if (identity.isPresent()) {
            request.setSecurityContext(identity.get());
            return;
        }
        String correlationId = request.getHeaderString(CorrelationIds.HEADER);
        request.abortWith(Response.status(Response.Status.UNAUTHORIZED)
                .type(MediaType.APPLICATION_JSON_TYPE)
                .header(HttpHeaders.WWW_AUTHENTICATE, TokenSecurityContext.BEARER)
                .entity(errors.of(ErrorCode.UNAUTHORIZED,
                        useKey ? ApiKeyServiceBean.KEY_INVALID : AuthServiceBean.TOKEN_INVALID, List.of(), correlationId))
                .build());
    }

    private Optional<TokenSecurityContext> fromToken(String authorization, boolean secure) {
        String token = AuthMapper.bearerToken(authorization);
        Optional<TokenClaims> claims = token == null ? Optional.empty() : jwt.verify(token);
        return claims.map(valid -> new TokenSecurityContext(valid, secure));
    }

    /**
     * The API key this request must be checked with, or {@code null}: the request is public, has no key, or also has
     * an {@code Authorization} header. A login wins over a key, so a request never has two identities.
     */
    public static String keyToCheck(ContainerRequestContext request) {
        String key = request.getHeaderString(API_KEY_HEADER);
        return key == null || request.getHeaderString(HttpHeaders.AUTHORIZATION) != null
                || AuthRules.isPublic(request.getMethod(), request.getUriInfo().getRequestUri().getRawPath())
                ? null : key.trim();
    }

    /** The owner found earlier by the host ({@link #KEY_OWNER}); otherwise looked up here. */
    private Optional<Users> ownerOf(ContainerRequestContext request, String key) {
        return request.getProperty(KEY_OWNER) instanceof Optional<?> found
                ? found.map(Users.class::cast) : keys.authenticate(key);
    }

    private static TokenSecurityContext forOwner(Users owner, boolean secure) {
        return new TokenSecurityContext(owner.getUsername(),
                owner.getRolesList().stream().map(Roles::getName).toList(), secure, API_KEY_HEADER);
    }
}
