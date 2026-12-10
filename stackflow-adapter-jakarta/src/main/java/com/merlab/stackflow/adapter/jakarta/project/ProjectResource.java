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
package com.merlab.stackflow.adapter.jakarta.project;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.application.project.ProjectService;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.project.ProjectDTO;
import com.merlab.stackflow.contract.project.ProjectExamples;
import com.merlab.stackflow.contract.project.ProjectMemberDTO;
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

/**
 * {@code /projects} (C4.2) and their members (C4.3, DISENO_REST_UNIFICADO Annex A.3). Role ANALYST; which projects a user sees and may change is
 * decided by {@link ProjectService}. Thin: {@link ProjectMapper} converts.
 */
@Path(ApiPaths.Projects.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ANALYST)
@Tag(name = "Projects", description = "Projects are private: the owner, the members and an ADMIN see them; only the "
        + "owner and an ADMIN change them.")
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
                examples = @ExampleObject(name = "forbidden", summary = "A viewer calls /projects",
                        value = AuthExamples.ERROR_FORBIDDEN)))
public class ProjectResource {

    private static final String ID = "Id of the project, from GET /projects or the answer of POST /projects";

    private final ProjectService projects;

    @Inject
    public ProjectResource(ProjectService projects) {
        this.projects = projects;
    }

    @GET
    @Operation(summary = "List my projects",
            description = "The projects you own or are a member of, ordered by id; an ADMIN gets all.")
    @APIResponse(responseCode = "200", description = "The projects, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = ProjectDTO.class),
                    examples = @ExampleObject(name = "projects", summary = "Two projects",
                            value = ProjectExamples.LIST)))
    public List<ProjectDTO> list(@Context SecurityContext security) {
        return ProjectMapper.toDTOs(projects.list(name(security), admin(security)));
    }

    @GET
    @Path(ApiPaths.Projects.BY_ID)
    @Operation(summary = "Get a project")
    @APIResponse(responseCode = "200", description = "The project",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ProjectDTO.class),
                    examples = @ExampleObject(name = "project", summary = "The project",
                            value = ProjectExamples.PROJECT)))
    @APIResponse(responseCode = "404", description = "No such project, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ProjectExamples.ERROR_NOT_FOUND)))
    public ProjectDTO get(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return ProjectMapper.toDTO(projects.get(name(security), admin(security), id));
    }

    @POST
    @Operation(summary = "Create a project",
            description = "You become its owner. Only name and description are read; the server sets the rest.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = ProjectDTO.class),
            examples = {
                @ExampleObject(name = "audio", summary = "An audio project", value = ProjectExamples.CREATE),
                @ExampleObject(name = "minimal", summary = "Only a name", value = ProjectExamples.CREATE_MINIMAL)}))
    @APIResponse(responseCode = "201", description = "Created",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ProjectDTO.class),
                    examples = @ExampleObject(name = "project", summary = "The project",
                            value = ProjectExamples.PROJECT)))
    @APIResponse(responseCode = "400", description = "No name, or name or description too long",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "invalid", summary = "No name",
                            value = ProjectExamples.ERROR_VALIDATION)))
    public Response create(@Valid @NotNull ProjectDTO body, @Context SecurityContext security) {
        return Response.status(Response.Status.CREATED)
                .entity(ProjectMapper.toDTO(projects.create(name(security), body.name(), body.description())))
                .build();
    }

    @PUT
    @Path(ApiPaths.Projects.BY_ID)
    @Operation(summary = "Change a project",
            description = "Replaces name and description; without description the old one is removed. Owner and "
                    + "members stay.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = ProjectDTO.class),
            examples = @ExampleObject(name = "update", summary = "New description", value = ProjectExamples.UPDATE)))
    @APIResponse(responseCode = "200", description = "Changed",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ProjectDTO.class),
                    examples = @ExampleObject(name = "project", summary = "The project",
                            value = ProjectExamples.PROJECT)))
    @APIResponse(responseCode = "400", description = "No name, or name or description too long",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "invalid", summary = "No name",
                            value = ProjectExamples.ERROR_VALIDATION)))
    @APIResponse(responseCode = "403", description = "You are a member, not the owner",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notOwner", summary = "A member changes the project",
                            value = ProjectExamples.ERROR_NOT_OWNER)))
    @APIResponse(responseCode = "404", description = "No such project, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ProjectExamples.ERROR_NOT_FOUND)))
    public ProjectDTO update(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull ProjectDTO body, @Context SecurityContext security) {
        return ProjectMapper.toDTO(
                projects.update(name(security), admin(security), id, body.name(), body.description()));
    }

    @DELETE
    @Path(ApiPaths.Projects.BY_ID)
    @Operation(summary = "Delete a project", description = "Also removes its list of members, not the users.")
    @APIResponse(responseCode = "204", description = "Deleted")
    @APIResponse(responseCode = "403", description = "You are a member, not the owner",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notOwner", summary = "A member changes the project",
                            value = ProjectExamples.ERROR_NOT_OWNER)))
    @APIResponse(responseCode = "404", description = "No such project, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ProjectExamples.ERROR_NOT_FOUND)))
    @APIResponse(responseCode = "409", description = "Signals belong to the project",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "hasSignals", summary = "It has signals",
                            value = ProjectExamples.ERROR_HAS_SIGNALS)))
    public Response delete(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        projects.delete(name(security), admin(security), id);
        return Response.noContent().build();
    }

    @GET
    @Path(ApiPaths.Projects.MEMBERS)
    @Operation(summary = "List the members", description = "Without the owner. For the owner and an ADMIN.")
    @APIResponse(responseCode = "200", description = "The members, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = ProjectMemberDTO.class),
                    examples = @ExampleObject(name = "members", summary = "Two members",
                            value = ProjectExamples.MEMBERS)))
    @APIResponse(responseCode = "403", description = "You are a member, not the owner",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notOwner", summary = "A member calls it",
                            value = ProjectExamples.ERROR_MEMBERS_NOT_OWNER)))
    @APIResponse(responseCode = "404", description = "No such project, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ProjectExamples.ERROR_NOT_FOUND)))
    public List<ProjectMemberDTO> members(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return ProjectMapper.toMemberDTOs(projects.members(name(security), admin(security), id));
    }

    @POST
    @Path(ApiPaths.Projects.MEMBERS)
    @Operation(summary = "Add a member",
            description = "The user then sees the project. Only userId is read. For the owner and an ADMIN.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = ProjectMemberDTO.class),
            examples = @ExampleObject(name = "member", summary = "User 4 (buddy)",
                    value = ProjectExamples.ADD_MEMBER)))
    @APIResponse(responseCode = "201", description = "Added",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ProjectMemberDTO.class),
                    examples = @ExampleObject(name = "member", summary = "The new member",
                            value = ProjectExamples.MEMBER)))
    @APIResponse(responseCode = "400", description = "No userId, or there is no such user",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "unknownUser", summary = "Unknown user",
                            value = ProjectExamples.ERROR_UNKNOWN_USER)))
    @APIResponse(responseCode = "403", description = "You are a member, not the owner",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notOwner", summary = "A member calls it",
                            value = ProjectExamples.ERROR_MEMBERS_NOT_OWNER)))
    @APIResponse(responseCode = "404", description = "No such project, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ProjectExamples.ERROR_NOT_FOUND)))
    @APIResponse(responseCode = "409", description = "The user is the owner or already a member",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "alreadyMember", summary = "Already a member",
                            value = ProjectExamples.ERROR_ALREADY_MEMBER)))
    public Response addMember(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull ProjectMemberDTO body, @Context SecurityContext security) {
        return Response.status(Response.Status.CREATED)
                .entity(ProjectMapper.toMemberDTO(
                        projects.addMember(name(security), admin(security), id, body.userId())))
                .build();
    }

    @DELETE
    @Path(ApiPaths.Projects.MEMBER)
    @Operation(summary = "Remove a member",
            description = "The user no longer sees the project; the user itself stays. For the owner and an ADMIN.")
    @APIResponse(responseCode = "204", description = "Removed")
    @APIResponse(responseCode = "403", description = "You are a member, not the owner",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notOwner", summary = "A member calls it",
                            value = ProjectExamples.ERROR_MEMBERS_NOT_OWNER)))
    @APIResponse(responseCode = "404", description = "No such project, or the user is not a member",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notAMember", summary = "Not a member",
                            value = ProjectExamples.ERROR_NOT_A_MEMBER)))
    public Response removeMember(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Parameter(description = "Id of the member, from GET /projects/{id}/members")
            @PathParam(ApiPaths.Params.USER_ID) long userId, @Context SecurityContext security) {
        projects.removeMember(name(security), admin(security), id, userId);
        return Response.noContent().build();
    }

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }

    private static boolean admin(SecurityContext security) {
        return security.isUserInRole(Roles.ADMIN);
    }
}
