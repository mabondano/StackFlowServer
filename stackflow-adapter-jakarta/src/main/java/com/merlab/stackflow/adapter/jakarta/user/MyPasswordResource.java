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
package com.merlab.stackflow.adapter.jakarta.user;

import com.merlab.stackflow.adapter.jakarta.auth.AuthMapper;
import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.auth.TokenDTO;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.user.PasswordChangeDTO;
import com.merlab.stackflow.contract.user.UserExamples;
import com.merlab.stackflow.security.AuthService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.SecurityContext;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * {@code /users/me/password} (FS6): everybody changes the own password. Its own class, because {@link UserResource} is for
 * administrators.
 */
@Path(ApiPaths.Users.RESOURCE + ApiPaths.Users.MY_PASSWORD)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.VIEWER)
@Tag(name = "Auth")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
public class MyPasswordResource {

    private final AuthService auth;

    @Inject
    public MyPasswordResource(AuthService auth) {
        this.auth = auth;
    }

    @PUT
    @Operation(summary = "Change my password", description = "All tokens of the user from before stop working at once; "
            + "continue with the token of the answer. API keys stay valid, and a WebSocket that is open stays open.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = PasswordChangeDTO.class),
            examples = @ExampleObject(name = "change", summary = "Write your passwords",
                    value = UserExamples.CHANGE_PASSWORD)))
    @APIResponse(responseCode = "200", description = "Changed: a new token, as after a login",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = TokenDTO.class),
                    examples = @ExampleObject(name = "token", summary = "Token of an analyst",
                            value = AuthExamples.TOKEN)))
    @APIResponse(responseCode = "400", description = "The password of now is wrong, or the new one is too short",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "current", summary = "Wrong password",
                            value = UserExamples.ERROR_CURRENT_PASSWORD)))
    @APIResponse(responseCode = "401", description = "No token, or an invalid or expired one",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                            value = AuthExamples.ERROR_TOKEN_INVALID)))
    @APIResponse(responseCode = "403", description = "With an API key instead of a login",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "key", summary = "With an API key",
                            value = UserExamples.ERROR_NEEDS_LOGIN)))
    public TokenDTO change(@Valid @NotNull PasswordChangeDTO body, @Context SecurityContext security) {
        AuthResource.requireLogin(security);
        return AuthMapper.toToken(auth.changePassword(security.getUserPrincipal().getName(), body.currentPassword(),
                body.newPassword()));
    }
}
