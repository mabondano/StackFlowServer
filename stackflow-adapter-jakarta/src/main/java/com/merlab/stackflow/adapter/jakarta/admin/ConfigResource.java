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
package com.merlab.stackflow.adapter.jakarta.admin;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.application.config.ConfigService;
import com.merlab.stackflow.contract.admin.ConfigEntryDTO;
import com.merlab.stackflow.contract.admin.ConfigExamples;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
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
 * {@code /admin/config} (C5.2, DISENO_REST_UNIFICADO Annex A.3): the table {@code config}, for an ADMIN. Thin:
 * {@link ConfigService} does the work, {@link ConfigMapper} converts and hides secrets.
 */
@Path(ApiPaths.Admin.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ADMIN)
@Tag(name = "Server configuration", description = "Settings of the server in the database (ADMIN). A change works at "
        + "once, without a restart. Used so far: stackflow.cors.origins, the web pages that may call the API; "
        + "stackflow.jobs.timeout.<job type>, the longest time of a background job, for example PT10M; and "
        + "stackflow.jobs.retries.<job type>, how often it is tried again if an engine cannot be reached, 0 to 10. A value in "
        + "a properties file or the environment wins over the one here.")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
@APIResponse(responseCode = "401", description = "No token or key, or an invalid or expired one",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token", value = AuthExamples.ERROR_TOKEN_INVALID)))
@APIResponse(responseCode = "403", description = "Logged in, but without the role ADMIN",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "forbidden", summary = "An analyst calls it", value = AuthExamples.ERROR_FORBIDDEN)))
public class ConfigResource {

    private final ConfigService config;

    @Inject
    public ConfigResource(ConfigService config) {
        this.config = config;
    }

    @GET
    @Path(ApiPaths.Admin.CONFIG)
    @Operation(summary = "List the entries", description = "What is stored in the database, ordered by key. A setting "
            + "that is not in the list has its default value. The value of a secret is shown as ***.")
    @APIResponse(responseCode = "200", description = "The entries, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = ConfigEntryDTO.class),
                    examples = @ExampleObject(name = "entries", summary = "One entry", value = ConfigExamples.LIST)))
    public List<ConfigEntryDTO> list() {
        return ConfigMapper.toDTOs(config.list());
    }

    @PUT
    @Path(ApiPaths.Admin.CONFIG_ENTRY)
    @Operation(summary = "Save an entry", description = "Creates or replaces it. The key in the path and in the body "
            + "must be the same. Secrets (names with password, secret, token or api-key) are refused: they belong in "
            + "config/stackflow.local.properties.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = ConfigEntryDTO.class),
            examples = {
                @ExampleObject(name = "cors", summary = "FlowScope in development (the default)",
                        value = ConfigExamples.SAVE_CORS),
                @ExampleObject(name = "corsTwo", summary = "Two web pages may call the API",
                        value = ConfigExamples.SAVE_CORS_TWO)}))
    @APIResponse(responseCode = "200", description = "Saved, and already in use",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ConfigEntryDTO.class),
                    examples = @ExampleObject(name = "entry", summary = "The entry", value = ConfigExamples.ENTRY)))
    @APIResponse(responseCode = "400", description = "The keys differ, the key is the name of a secret, or an unknown type",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = {
                        @ExampleObject(name = "keyMismatch", summary = "Two different keys", value = ConfigExamples.ERROR_KEY_MISMATCH),
                        @ExampleObject(name = "secret", summary = "A secret", value = ConfigExamples.ERROR_SECRET)}))
    public ConfigEntryDTO save(@Parameter(description = "The same key as in the body, for example stackflow.cors.origins")
            @PathParam(ApiPaths.Params.KEY) String key, @Valid @NotNull ConfigEntryDTO body,
            @Context SecurityContext security) {
        if (!key.equals(body.key())) {
            throw new ValidationFailedException("Request is invalid",
                    List.of(new ErrorDetail("key", "must be the key in the path: " + key)));
        }
        return ConfigMapper.toDTO(config.save(security.getUserPrincipal().getName(), key, body.value(), body.type()));
    }

    @DELETE
    @Path(ApiPaths.Admin.CONFIG_ENTRY)
    @Operation(summary = "Delete an entry", description = "Then the default value counts again.")
    @APIResponse(responseCode = "204", description = "Deleted")
    @APIResponse(responseCode = "404", description = "No entry with this key",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown key", value = ConfigExamples.ERROR_NOT_FOUND)))
    public Response delete(@Parameter(description = "Key of the entry, from GET /admin/config")
            @PathParam(ApiPaths.Params.KEY) String key, @Context SecurityContext security) {
        config.delete(security.getUserPrincipal().getName(), key);
        return Response.noContent().build();
    }
}
