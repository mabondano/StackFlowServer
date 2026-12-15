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
package com.merlab.stackflow.adapter.jakarta.workspace;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.workspace.WorkspaceDTO;
import com.merlab.stackflow.contract.workspace.WorkspaceExamples;
import com.merlab.stackflow.scenario.WorkspaceService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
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

/** {@code /workspaces} (GSM4.3, DISENO_GSM §3): which object is open and how the screen looks. */
@Path(ApiPaths.Workspaces.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ANALYST)
@Tag(name = "Workspaces", description = "Which object you have open and how your screen looks; never data or results. A "
        + "workspace is personal: only you and an ADMIN see it.")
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
                examples = @ExampleObject(name = "forbidden", summary = "A viewer calls /workspaces",
                        value = AuthExamples.ERROR_FORBIDDEN)))
public class WorkspaceResource {

    private static final String ID = "Id of the workspace, from GET /workspaces or the answer of POST /workspaces";

    private final WorkspaceService workspaces;

    @Inject
    public WorkspaceResource(WorkspaceService workspaces) {
        this.workspaces = workspaces;
    }

    @GET
    @Operation(summary = "List my workspaces", description = "Ordered by id; an ADMIN gets all. objectAvailable is false if "
            + "the object was deleted or you may no longer see it.")
    @APIResponse(responseCode = "200", description = "The workspaces, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = WorkspaceDTO.class),
                    examples = @ExampleObject(name = "workspaces", summary = "Two workspaces",
                            value = WorkspaceExamples.LIST)))
    public List<WorkspaceDTO> list(@Context SecurityContext security) {
        return workspaces.list(name(security), admin(security)).stream().map(WorkspaceMapper::toDTO).toList();
    }

    @GET
    @Path(ApiPaths.Workspaces.BY_ID)
    @Operation(summary = "Get a workspace")
    @APIResponse(responseCode = "200", description = "The workspace",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = WorkspaceDTO.class),
                    examples = @ExampleObject(name = "workspace", summary = "The workspace",
                            value = WorkspaceExamples.WORKSPACE)))
    @APIResponse(responseCode = "404", description = "No such workspace, or it belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = WorkspaceExamples.ERROR_NOT_FOUND)))
    public WorkspaceDTO get(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return WorkspaceMapper.toDTO(workspaces.get(name(security), admin(security), id));
    }

    @POST
    @Operation(summary = "Create a workspace", description = "objectId is the id of a project, a scenario or a use case "
            + "that you see, from GET /projects, GET /scenarios or GET /usecases; several workspaces may open the same "
            + "one. uiState is free JSON of the web page, at most 256 KiB; the server only keeps it.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = WorkspaceDTO.class),
            examples = {
                @ExampleObject(name = "editor", summary = "A project in the full editor",
                        value = WorkspaceExamples.CREATE),
                @ExampleObject(name = "minimal", summary = "Without a state of the screen",
                        value = WorkspaceExamples.CREATE_MINIMAL)}))
    @APIResponse(responseCode = "201", description = "Created",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = WorkspaceDTO.class),
                    examples = @ExampleObject(name = "workspace", summary = "The workspace",
                            value = WorkspaceExamples.WORKSPACE)))
    @APIResponse(responseCode = "400", description = "A field is wrong, uiState is too large, or you cannot open it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "object", summary = "Unknown project",
                            value = WorkspaceExamples.ERROR_OBJECT)))
    public Response create(@Valid @NotNull WorkspaceDTO body, @Context SecurityContext security) {
        return Response.status(Response.Status.CREATED)
                .entity(WorkspaceMapper.toDTO(workspaces.create(name(security), admin(security), body.name(),
                        body.objectType(), body.objectId(), body.uiState())))
                .build();
    }

    @PUT
    @Path(ApiPaths.Workspaces.BY_ID)
    @Operation(summary = "Change a workspace", description = "Replaces name, object and uiState; without uiState the old "
            + "one is removed. If the object is gone, the workspace can still be changed while it keeps that object.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = WorkspaceDTO.class),
            examples = @ExampleObject(name = "update", summary = "Another layout", value = WorkspaceExamples.UPDATE)))
    @APIResponse(responseCode = "200", description = "Changed",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = WorkspaceDTO.class),
                    examples = @ExampleObject(name = "workspace", summary = "The workspace",
                            value = WorkspaceExamples.WORKSPACE)))
    @APIResponse(responseCode = "400", description = "A field is wrong, uiState is too large, or you cannot open it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "object", summary = "Unknown project",
                            value = WorkspaceExamples.ERROR_OBJECT)))
    @APIResponse(responseCode = "404", description = "No such workspace, or it belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = WorkspaceExamples.ERROR_NOT_FOUND)))
    public WorkspaceDTO update(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull WorkspaceDTO body, @Context SecurityContext security) {
        return WorkspaceMapper.toDTO(workspaces.update(name(security), admin(security), id, body.name(),
                body.objectType(), body.objectId(), body.uiState()));
    }

    @DELETE
    @Path(ApiPaths.Workspaces.BY_ID)
    @Operation(summary = "Delete a workspace", description = "The object it has open stays.")
    @APIResponse(responseCode = "204", description = "Deleted")
    @APIResponse(responseCode = "404", description = "No such workspace, or it belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = WorkspaceExamples.ERROR_NOT_FOUND)))
    public Response delete(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        workspaces.delete(name(security), admin(security), id);
        return Response.noContent().build();
    }

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }

    private static boolean admin(SecurityContext security) {
        return security.isUserInRole(Roles.ADMIN);
    }
}
