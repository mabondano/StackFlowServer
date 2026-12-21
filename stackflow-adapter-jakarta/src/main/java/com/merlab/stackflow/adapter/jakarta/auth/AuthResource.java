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

import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.LoginDTO;
import com.merlab.stackflow.contract.auth.MeDTO;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.auth.TokenDTO;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.user.UserExamples;
import com.merlab.stackflow.domain.error.ForbiddenException;
import com.merlab.stackflow.security.AuthService;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.SecurityContext;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SecuritySchemeIn;
import org.eclipse.microprofile.openapi.annotations.enums.SecuritySchemeType;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.security.SecurityScheme;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * {@code /auth} (C3.2): login with user name and password, and the user behind a token. Login is public; for
 * {@code /auth/me} the {@link AuthFilter} has checked the token (C3.3) and put its user into the
 * {@link SecurityContext}. Thin: {@link AuthService} does the work,
 * {@link AuthMapper} converts.
 *
 * <p>OpenAPI: the scheme {@value #BEARER_AUTH} (HTTP Bearer, JWT) lets Swagger UI send the token; its login box is
 * {@code swagger-login.js} in the host. Every
 * endpoint that needs a token names it with {@code @SecurityRequirement}.</p>
 */
@Path(ApiPaths.Auth.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Auth", description = "Login: user name and password give a JWT, sent back as "
        + "'Authorization: Bearer <token>'.")
@SecurityScheme(securitySchemeName = AuthResource.BEARER_AUTH, type = SecuritySchemeType.HTTP, scheme = "bearer",
        bearerFormat = "JWT", description = "The token of POST /auth/login. In Swagger UI the login box on top of "
                + "the page sets it.")
@SecurityScheme(securitySchemeName = AuthResource.API_KEY_AUTH, type = SecuritySchemeType.APIKEY,
        in = SecuritySchemeIn.HEADER, apiKeyName = AuthFilter.API_KEY_HEADER,
        description = "For programs: a key of POST /api-keys. People use the login box on top of the page.")
public class AuthResource {

    /** Name of the OpenAPI security scheme for {@code X-API-Key: <secret>} (C3.5). */
    public static final String API_KEY_AUTH = "apiKeyAuth";

    /** Name of the OpenAPI security scheme for {@code Authorization: Bearer <token>}. */
    public static final String BEARER_AUTH = "bearerAuth";

    private final AuthService auth;

    @Inject
    public AuthResource(AuthService auth) {
        this.auth = auth;
    }

    @POST
    @Path(ApiPaths.Auth.LOGIN)
    @PermitAll
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Log in",
            description = "Checks user name and password and returns a signed token (JWT, valid 8 hours by "
                    + "default) with the roles of the user.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = LoginDTO.class),
            examples = {
                @ExampleObject(name = "admin", summary = "Administrator (write your password)",
                        value = AuthExamples.LOGIN_ADMIN),
                @ExampleObject(name = "grace", summary = "Analyst grace (create her first with POST /users)",
                        value = AuthExamples.LOGIN)}))
    @APIResponse(responseCode = "200", description = "Logged in: the token",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = TokenDTO.class),
                    examples = @ExampleObject(name = "token", summary = "Token of an analyst",
                            value = AuthExamples.TOKEN)))
    @APIResponse(responseCode = "400", description = "The body is not valid JSON or breaks the rules of LoginDTO",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = {
                        @ExampleObject(name = "invalid", summary = "Empty password",
                                value = AuthExamples.ERROR_VALIDATION),
                        @ExampleObject(name = "badJson", summary = "Broken JSON",
                                value = AuthExamples.ERROR_INVALID_JSON)}))
    @APIResponse(responseCode = "401", description = "Unknown user or wrong password (the same answer for both)",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "loginFailed", summary = "Login failed",
                            value = AuthExamples.ERROR_LOGIN_FAILED)))
    public TokenDTO login(@Valid @NotNull LoginDTO body) {
        return AuthMapper.toToken(auth.login(body.username(), body.password()));
    }

    @POST
    @Path(ApiPaths.Auth.REFRESH)
    @RolesAllowed(Roles.VIEWER)
    @Operation(summary = "Stay logged in", description = "Gives a new token for the one of the Authorization header, without "
            + "the password and with the roles of today. It works until 24 hours after the login (stackflow.jwt.maxSession); "
            + "near that time expiresAt is earlier than usual. The old token stays valid until it expires.")
    @SecurityRequirement(name = BEARER_AUTH)
    @APIResponse(responseCode = "200", description = "The new token, as after a login",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = TokenDTO.class),
                    examples = @ExampleObject(name = "token", summary = "Token of an analyst",
                            value = AuthExamples.TOKEN)))
    @APIResponse(responseCode = "401", description = "No valid token, or the login is too old: log in again",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                            value = AuthExamples.ERROR_TOKEN_INVALID)))
    @APIResponse(responseCode = "403", description = "An API key cannot be renewed",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "key", summary = "With an API key",
                            value = UserExamples.ERROR_NEEDS_LOGIN)))
    public TokenDTO refresh(@Context SecurityContext security, @Context HttpHeaders headers) {
        requireLogin(security);
        return AuthMapper.toToken(auth.refresh(AuthMapper.bearerToken(headers.getHeaderString(HttpHeaders.AUTHORIZATION))));
    }

    /** Somebody who wrote the password, and not a program with a key. */
    public static void requireLogin(SecurityContext security) {
        if (!TokenSecurityContext.BEARER.equals(security.getAuthenticationScheme())) {
            throw new ForbiddenException("This needs a login; an API key is not enough");
        }
    }

    @GET
    @Path(ApiPaths.Auth.ME)
    @RolesAllowed(Roles.VIEWER)
    @Operation(summary = "Who am I", description = "The user behind the token of the Authorization header. "
            + "In Swagger UI: log in with the box on top of the page.")
    @SecurityRequirement(name = BEARER_AUTH)
    @SecurityRequirement(name = API_KEY_AUTH)
    @APIResponse(responseCode = "200", description = "The user of the token",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = MeDTO.class),
                    examples = @ExampleObject(name = "me", summary = "Analyst grace", value = AuthExamples.ME)))
    @APIResponse(responseCode = "401", description = "No token, or an invalid or expired one",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                            value = AuthExamples.ERROR_TOKEN_INVALID)))
    public MeDTO me(@Context SecurityContext security) {
        return AuthMapper.toMe(auth.currentUser(
                security.getUserPrincipal() == null ? null : security.getUserPrincipal().getName()));
    }
}
