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

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.user.UserSettingDTO;
import com.merlab.stackflow.contract.user.UserSettingExamples;
import com.merlab.stackflow.security.UserSettingService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.SecurityContext;
import java.util.List;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * {@code /users/me/settings} (C4.1, DISENO_REST_UNIFICADO Annex A.3): everybody reads and changes the own settings. Its
 * own class, because {@link UserResource} is for administrators. Thin: {@link UserSettingService} does the work,
 * {@link UserSettingMapper} converts.
 */
@Path(ApiPaths.Users.RESOURCE + ApiPaths.Users.MY_SETTINGS)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.VIEWER)
@Tag(name = "My settings", description = "Personal settings of the logged-in user, for example theme or language.")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
@APIResponse(responseCode = "401", description = "No token or key, or an invalid or expired one",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                        value = AuthExamples.ERROR_TOKEN_INVALID)))
public class UserSettingResource {

    private final UserSettingService settings;

    @Inject
    public UserSettingResource(UserSettingService settings) {
        this.settings = settings;
    }

    @GET
    @Operation(summary = "Read my settings",
            description = "All settings of the logged-in user, ordered by key. Empty until the first PUT.")
    @APIResponse(responseCode = "200", description = "The own settings, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = UserSettingDTO.class),
                    examples = @ExampleObject(name = "settings", summary = "Four settings",
                            value = UserSettingExamples.LIST)))
    public List<UserSettingDTO> list(@Context SecurityContext security) {
        return UserSettingMapper.toDTOs(settings.list(security.getUserPrincipal().getName()));
    }

    @PUT
    @Operation(summary = "Save my settings",
            description = "Creates or replaces the keys in the list; all other settings stay as they are. The answer "
                    + "has all settings. updatedAt is set by the server.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(type = SchemaType.ARRAY, implementation = UserSettingDTO.class),
            examples = {
                @ExampleObject(name = "several", summary = "One setting of each type", value = UserSettingExamples.SAVE),
                @ExampleObject(name = "one", summary = "Only the language", value = UserSettingExamples.SAVE_ONE)}))
    @APIResponse(responseCode = "200", description = "Saved; all settings of the user",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = UserSettingDTO.class),
                    examples = @ExampleObject(name = "settings", summary = "Four settings",
                            value = UserSettingExamples.LIST)))
    @APIResponse(responseCode = "400", description = "A key with spaces, an unknown type or a value that is too long; "
            + "nothing is saved",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "invalid", summary = "Unknown type",
                            value = UserSettingExamples.ERROR_VALIDATION)))
    public List<UserSettingDTO> save(@NotNull List<@NotNull @Valid UserSettingDTO> body,
            @Context SecurityContext security) {
        return UserSettingMapper.toDTOs(
                settings.save(security.getUserPrincipal().getName(), UserSettingMapper.toEntities(body)));
    }
}
