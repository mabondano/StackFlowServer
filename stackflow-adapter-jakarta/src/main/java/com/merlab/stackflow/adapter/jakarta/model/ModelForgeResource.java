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
package com.merlab.stackflow.adapter.jakarta.model;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.model.ModelForgeExamples;
import com.merlab.stackflow.contract.model.ModelForgeModelDTO;
import com.merlab.stackflow.contract.model.ModelForgeStatusDTO;
import com.merlab.stackflow.ports.ModelForgePort;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** {@code /modelforge} (H3.4, DA-023): what the server knows about the models on the Mac mini. It only reads. */
@Path(ApiPaths.ModelForge.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ANALYST)
@Tag(name = "ModelForge", description = "The models on the Mac mini. They stay there; here you only see what they are.")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
@APIResponse(responseCode = "401", description = "No token or key, or an invalid or expired one",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                        value = AuthExamples.ERROR_TOKEN_INVALID)))
@APIResponse(responseCode = "403", description = "Logged in, but without the role ANALYST",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "forbidden", summary = "A viewer calls it",
                        value = AuthExamples.ERROR_FORBIDDEN)))
public class ModelForgeResource {

    private final ModelForgePort modelForge;

    @Inject
    public ModelForgeResource(ModelForgePort modelForge) {
        this.modelForge = modelForge;
    }

    @GET
    @Path(ApiPaths.ModelForge.STATUS)
    @Operation(summary = "Can ModelForge be used?", description = "Asks the Mac mini now. It always answers 200; message "
            + "says why ModelForge cannot be used.")
    @APIResponse(responseCode = "200", description = "The state of ModelForge",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ModelForgeStatusDTO.class),
                    examples = {
                        @ExampleObject(name = "up", summary = "It answers", value = ModelForgeExamples.STATUS_UP),
                        @ExampleObject(name = "down", summary = "The Mac mini is off",
                                value = ModelForgeExamples.STATUS_DOWN),
                        @ExampleObject(name = "notInstalled", summary = "This server does not use ModelForge",
                                value = ModelForgeExamples.STATUS_NOT_INSTALLED)}))
    public ModelForgeStatusDTO status() {
        return ModelForgeMapper.toDTO(modelForge.status());
    }

    @GET
    @Path(ApiPaths.ModelForge.MODELS)
    @Operation(summary = "List the models of the Mac mini", description = "In the order of ModelForge. They are not the "
            + "models of GET /models, which belong to this server.")
    @APIResponse(responseCode = "200", description = "The models, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = ModelForgeModelDTO.class),
                    examples = @ExampleObject(name = "models", summary = "Two models", value = ModelForgeExamples.MODELS)))
    @APIResponse(responseCode = "503", description = "ModelForge is not installed, or it cannot be used now",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = {
                        @ExampleObject(name = "notInstalled", summary = "This server does not use ModelForge",
                                value = ModelForgeExamples.ERROR_NOT_INSTALLED),
                        @ExampleObject(name = "unavailable", summary = "The Mac mini is off",
                                value = ModelForgeExamples.ERROR_UNAVAILABLE)}))
    @APIResponse(responseCode = "504", description = "The Mac mini takes too long",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "timeout", summary = "No answer in time",
                            value = ModelForgeExamples.ERROR_TIMEOUT)))
    public List<ModelForgeModelDTO> models() {
        return modelForge.models().stream().map(ModelForgeMapper::toDTO).toList();
    }
}
