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

import com.merlab.stackflow.contract.auth.ApiKeyCreateDTO;
import com.merlab.stackflow.contract.auth.ApiKeyCreatedDTO;
import com.merlab.stackflow.contract.auth.ApiKeyDTO;
import com.merlab.stackflow.contract.auth.ApiKeyExamples;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.security.ApiKeyService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import java.util.List;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * {@code /api-keys} (C3.5, DISENO_REST_UNIFICADO Annex A.3): every user manages the own keys; an ADMIN may also delete
 * those of others. Thin: {@link ApiKeyService} does the work, {@link ApiKeyMapper} converts. The header
 * {@code X-API-Key} is checked by the {@link AuthFilter}.
 */
@Path(ApiPaths.ApiKeys.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.VIEWER)
@Tag(name = "API keys", description = "Keys for programs (machines), sent as header X-API-Key instead of a login. A key "
        + "acts as the user who created it. People do not need one: in Swagger UI the login box is enough.")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
@APIResponse(responseCode = "401", description = "No token or key, or an invalid or expired one",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                        value = AuthExamples.ERROR_TOKEN_INVALID)))
public class ApiKeyResource {

    private final ApiKeyService keys;

    @Inject
    public ApiKeyResource(ApiKeyService keys) {
        this.keys = keys;
    }

    @GET
    @Operation(summary = "List my API keys", description = "The keys of the logged-in user, without their secrets.")
    @APIResponse(responseCode = "200", description = "The own keys, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = ApiKeyDTO.class),
                    examples = @ExampleObject(name = "keys", summary = "Two keys", value = ApiKeyExamples.LIST)))
    public List<ApiKeyDTO> list(@Context SecurityContext security) {
        return ApiKeyMapper.toDTOs(keys.list(security.getUserPrincipal().getName()));
    }

    @POST
    @Operation(summary = "Create an API key",
            description = "The answer contains the secret. It is shown only this once: the server keeps only its hash. "
                    + "Without expiresAt the key does not expire.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = ApiKeyCreateDTO.class),
            examples = {
                @ExampleObject(name = "noExpiry", summary = "Does not expire", value = ApiKeyExamples.CREATE),
                @ExampleObject(name = "expiring", summary = "Expires at the end of 2030",
                        value = ApiKeyExamples.CREATE_EXPIRING)}))
    @APIResponse(responseCode = "201", description = "Created; store the secret now",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ApiKeyCreatedDTO.class),
                    examples = @ExampleObject(name = "created", summary = "The new key and its secret",
                            value = ApiKeyExamples.CREATED)))
    @APIResponse(responseCode = "400", description = "No name, or expiresAt is not a time in the future",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "invalid", summary = "Expiry in the past",
                            value = ApiKeyExamples.ERROR_VALIDATION)))
    public Response create(@Valid @NotNull ApiKeyCreateDTO body, @Context SecurityContext security) {
        return Response.status(Response.Status.CREATED)
                .entity(ApiKeyMapper.toCreatedDTO(
                        keys.create(security.getUserPrincipal().getName(), body.name(), body.expiresAt())))
                .build();
    }

    @DELETE
    @Path(ApiPaths.ApiKeys.BY_ID)
    @Operation(summary = "Delete an API key",
            description = "The key stops working at once. Everybody deletes the own keys; an ADMIN also those of others.")
    @APIResponse(responseCode = "204", description = "Deleted")
    @APIResponse(responseCode = "404", description = "No such key, or it belongs to someone else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ApiKeyExamples.ERROR_NOT_FOUND)))
    public Response delete(@Parameter(description = "Id of the key, from GET /api-keys")
            @PathParam(ApiPaths.Params.ID) long id, @Context SecurityContext security) {
        keys.delete(security.getUserPrincipal().getName(), id, security.isUserInRole(Roles.ADMIN));
        return Response.noContent().build();
    }
}
