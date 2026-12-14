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
package com.merlab.stackflow.adapter.jakarta.data;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.application.data.DataService;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.data.DataExamples;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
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
import com.merlab.stackflow.contract.data.SignalGroupDTO;

/** Groups of signals (F2.4). You see only your groups; an ADMIN sees all. */
@Path(ApiPaths.SignalGroups.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ANALYST)
@Tag(name = "Signal groups", description = "Named groups of your signals, such as the channels of one recording.")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
@APIResponse(responseCode = "401", description = "No token or key, or an invalid or expired one",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                        value = AuthExamples.ERROR_TOKEN_INVALID)))
@APIResponse(responseCode = "403", description = "Logged in, but without the role ANALYST",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "forbidden", summary = "A viewer calls it",
                        value = AuthExamples.ERROR_FORBIDDEN)))
public class SignalGroupResource {

    private static final String ID = "Id of the group, from GET /signal-groups";
    private static final String SIGNAL_ID = "Id of one of your signals, from GET /signals";

    private final DataService data;

    @Inject
    public SignalGroupResource(DataService data) {
        this.data = data;
    }

    @GET
    @Operation(summary = "List my signal groups", description = "An ADMIN gets all.")
    @APIResponse(responseCode = "200", description = "The groups, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = SignalGroupDTO.class),
                    examples = @ExampleObject(name = "groups", summary = "One group", value = DataExamples.GROUPS)))
    public List<SignalGroupDTO> list(@Context SecurityContext security) {
        return data.groups(name(security), admin(security)).stream().map(DataMapper::toDTO).toList();
    }

    @GET
    @Path(ApiPaths.SignalGroups.BY_ID)
    @Operation(summary = "Get a signal group")
    @APIResponse(responseCode = "200", description = "The group",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = SignalGroupDTO.class),
                    examples = @ExampleObject(name = "group", summary = "A group", value = DataExamples.GROUP)))
    @APIResponse(responseCode = "404", description = "No such group, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = DataExamples.ERROR_GROUP_NOT_FOUND)))
    public SignalGroupDTO get(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return DataMapper.toDTO(data.group(name(security), admin(security), id));
    }

    @POST
    @Operation(summary = "Create a signal group",
            description = "Only name and description are read; add the signals with PUT /signal-groups/{id}/signals/"
                    + "{signalId}.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = SignalGroupDTO.class),
            examples = @ExampleObject(name = "stereo", summary = "Two channels", value = DataExamples.GROUP_CREATE)))
    @APIResponse(responseCode = "201", description = "Created",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = SignalGroupDTO.class),
                    examples = @ExampleObject(name = "group", summary = "A group", value = DataExamples.GROUP)))
    @APIResponse(responseCode = "400", description = "No name, or a field too long",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "invalid", summary = "No name",
                            value = DataExamples.ERROR_VALIDATION)))
    public Response create(@Valid @NotNull SignalGroupDTO body, @Context SecurityContext security) {
        return Response.status(Response.Status.CREATED)
                .entity(DataMapper.toDTO(data.createGroup(name(security), body.name(), body.description()))).build();
    }

    @PUT
    @Path(ApiPaths.SignalGroups.BY_ID)
    @Operation(summary = "Change a signal group", description = "Replaces name and description; the signals stay.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = SignalGroupDTO.class),
            examples = @ExampleObject(name = "stereo", summary = "Two channels", value = DataExamples.GROUP_CREATE)))
    @APIResponse(responseCode = "200", description = "Changed",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = SignalGroupDTO.class),
                    examples = @ExampleObject(name = "group", summary = "A group", value = DataExamples.GROUP)))
    @APIResponse(responseCode = "400", description = "No name, or a field too long",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "invalid", summary = "No name",
                            value = DataExamples.ERROR_VALIDATION)))
    @APIResponse(responseCode = "404", description = "No such group, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = DataExamples.ERROR_GROUP_NOT_FOUND)))
    public SignalGroupDTO update(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull SignalGroupDTO body, @Context SecurityContext security) {
        return DataMapper.toDTO(data.updateGroup(name(security), admin(security), id, body.name(),
                body.description()));
    }

    @DELETE
    @Path(ApiPaths.SignalGroups.BY_ID)
    @Operation(summary = "Delete a signal group", description = "Its signals stay.")
    @APIResponse(responseCode = "204", description = "Deleted")
    @APIResponse(responseCode = "404", description = "No such group, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = DataExamples.ERROR_GROUP_NOT_FOUND)))
    public Response delete(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        data.deleteGroup(name(security), admin(security), id);
        return Response.noContent().build();
    }

    @PUT
    @Path(ApiPaths.SignalGroups.SIGNAL)
    @Operation(summary = "Add a signal to the group", description = "Nothing changes if it is there already.")
    @APIResponse(responseCode = "200", description = "The group",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = SignalGroupDTO.class),
                    examples = @ExampleObject(name = "group", summary = "A group", value = DataExamples.GROUP)))
    @APIResponse(responseCode = "404", description = "No such group, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = DataExamples.ERROR_GROUP_NOT_FOUND)))
    public SignalGroupDTO addSignal(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Parameter(description = SIGNAL_ID) @PathParam(ApiPaths.Params.SIGNAL_ID) long signalId,
            @Context SecurityContext security) {
        return DataMapper.toDTO(data.addSignal(name(security), admin(security), id, signalId));
    }

    @DELETE
    @Path(ApiPaths.SignalGroups.SIGNAL)
    @Operation(summary = "Take a signal out of the group", description = "The signal stays.")
    @APIResponse(responseCode = "200", description = "The group",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = SignalGroupDTO.class),
                    examples = @ExampleObject(name = "group", summary = "A group", value = DataExamples.GROUP)))
    @APIResponse(responseCode = "404", description = "No such group, or not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = DataExamples.ERROR_GROUP_NOT_FOUND)))
    public SignalGroupDTO removeSignal(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Parameter(description = SIGNAL_ID) @PathParam(ApiPaths.Params.SIGNAL_ID) long signalId,
            @Context SecurityContext security) {
        return DataMapper.toDTO(data.removeSignal(name(security), admin(security), id, signalId));
    }

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }

    private static boolean admin(SecurityContext security) {
        return security.isUserInRole(Roles.ADMIN);
    }
}
