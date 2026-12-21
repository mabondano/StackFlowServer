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
import com.merlab.stackflow.contract.common.CommonExamples;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.user.RoleAssignmentDTO;
import com.merlab.stackflow.contract.user.UserCreateDTO;
import com.merlab.stackflow.contract.user.UserDTO;
import com.merlab.stackflow.contract.user.UserExamples;
import com.merlab.stackflow.contract.user.UserUpdateDTO;
import com.merlab.stackflow.security.UserService;
import com.merlab.stackflow.storage.entity.Users;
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
import jakarta.ws.rs.core.UriInfo;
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
 * {@code /users} (C2.3): the user CRUD of v1 plus {@code PUT /users/{id}/roles} (DISENO_REST_UNIFICADO §5.1 and
 * Annex A.3). Role ADMIN ({@code @RolesAllowed}, C3.4). Thin: {@link UserService} does the work,
 * {@link UserMapper} converts.
 */
@Path(ApiPaths.Users.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Users", description = "Users and their roles (ADMIN). Passwords are stored only as BCrypt hashes and "
        + "never returned.")
@SecurityRequirement(name = AuthResource.BEARER_AUTH)
@SecurityRequirement(name = AuthResource.API_KEY_AUTH)
@APIResponse(responseCode = "401", description = "No token, or an invalid or expired one (C3.3)",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "tokenInvalid", summary = "Missing or invalid token",
                        value = AuthExamples.ERROR_TOKEN_INVALID)))
@APIResponse(responseCode = "403", description = "Logged in, but without the role ADMIN (C3.4)",
        content = @Content(mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorDTO.class),
                examples = @ExampleObject(name = "forbidden", summary = "An analyst calls /users",
                        value = AuthExamples.ERROR_FORBIDDEN)))
@RolesAllowed(Roles.ADMIN)
public class UserResource {

    /** No example id on purpose: with one, a single "Execute" in Swagger UI would change or delete a real user. */
    private static final String CHANGED_ID = "Id of the user, from GET /users or the answer of POST /users";

    private final UserService users;

    @Inject
    public UserResource(UserService users) {
        this.users = users;
    }

    @GET
    @Operation(summary = "List all users", description = "Every user with its roles, ordered by id.")
    @APIResponse(responseCode = "200", description = "All users",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = UserDTO.class),
                    examples = @ExampleObject(name = "users", summary = "Three users",
                            value = UserExamples.USER_LIST)))
    @APIResponse(responseCode = "500", description = "Unexpected error",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "internalError", summary = "Unexpected error",
                            value = CommonExamples.ERROR_INTERNAL)))
    public List<UserDTO> list() {
        return UserMapper.toDTOs(users.listUsers());
    }

    @GET
    @Path(ApiPaths.Users.BY_ID)
    @Operation(summary = "Read one user")
    @APIResponse(responseCode = "200", description = "The user",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = UserDTO.class),
                    examples = @ExampleObject(name = "user", summary = "An analyst", value = UserExamples.USER)))
    @APIResponse(responseCode = "404", description = "No user with this id",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = UserExamples.ERROR_NOT_FOUND)))
    public UserDTO get(@Parameter(description = "User id; 3 is the administrator admin", example = "3")
            @PathParam(ApiPaths.Params.ID) long id) {
        return UserMapper.toDTO(users.getUserById(id));
    }

    @POST
    @Operation(summary = "Create a user",
            description = "Name and e-mail must be free. Without roles the user gets VIEWER. The password needs at "
                    + "least 10 characters and is stored as a BCrypt hash.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = UserCreateDTO.class),
            examples = {
                @ExampleObject(name = "analyst", summary = "New analyst", value = UserExamples.CREATE),
                @ExampleObject(name = "viewer", summary = "Without roles: VIEWER",
                        value = UserExamples.CREATE_VIEWER)}))
    @APIResponse(responseCode = "201", description = "Created; Location points to the new user",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = UserDTO.class),
                    examples = @ExampleObject(name = "created", summary = "The new user", value = UserExamples.USER)))
    @APIResponse(responseCode = "400", description = "The body breaks the rules of UserCreateDTO",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "invalid", summary = "Bad e-mail, short password",
                            value = UserExamples.ERROR_VALIDATION)))
    @APIResponse(responseCode = "409", description = "Name or e-mail already taken",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = {
                        @ExampleObject(name = "usernameTaken", summary = "Name taken",
                                value = UserExamples.ERROR_USERNAME_TAKEN),
                        @ExampleObject(name = "emailTaken", summary = "E-mail taken",
                                value = UserExamples.ERROR_EMAIL_TAKEN)}))
    public Response create(@Valid @NotNull UserCreateDTO body, @Context UriInfo uriInfo,
            @Context SecurityContext security) {
        Users saved = users.registerUser(name(security), UserMapper.toEntity(body), UserMapper.roleNames(body));
        return Response.created(uriInfo.getAbsolutePathBuilder().path(String.valueOf(saved.getId())).build())
                .entity(UserMapper.toDTO(saved))
                .build();
    }

    @PUT
    @Path(ApiPaths.Users.BY_ID)
    @Operation(summary = "Change e-mail or password",
            description = "A field left out is not changed. The name never changes; roles change with "
                    + "PUT /users/{id}/roles. A new password ends all sessions of this user, also your own; for yours "
                    + "there is PUT /users/me/password.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = UserUpdateDTO.class),
            examples = {
                @ExampleObject(name = "email", summary = "New e-mail", value = UserExamples.UPDATE_EMAIL),
                @ExampleObject(name = "password", summary = "New password", value = UserExamples.UPDATE_PASSWORD)}))
    @APIResponse(responseCode = "200", description = "The changed user",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = UserDTO.class),
                    examples = @ExampleObject(name = "user", summary = "The user", value = UserExamples.USER)))
    @APIResponse(responseCode = "400", description = "The body breaks the rules of UserUpdateDTO",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "invalid", summary = "Bad e-mail, short password",
                            value = UserExamples.ERROR_VALIDATION)))
    @APIResponse(responseCode = "404", description = "No user with this id",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = UserExamples.ERROR_NOT_FOUND)))
    @APIResponse(responseCode = "409", description = "The e-mail belongs to another user",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "emailTaken", summary = "E-mail taken",
                            value = UserExamples.ERROR_EMAIL_TAKEN)))
    public UserDTO update(@Parameter(description = CHANGED_ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull UserUpdateDTO body, @Context SecurityContext security) {
        return UserMapper.toDTO(users.updateUser(name(security), UserMapper.toEntity(id, body)));
    }

    @PUT
    @Path(ApiPaths.Users.ROLES)
    @Operation(summary = "Replace the roles of a user",
            description = "The body is the complete new set of roles (VIEWER, ANALYST, AUDITOR, ADMIN).")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = RoleAssignmentDTO.class),
            examples = @ExampleObject(name = "roles", summary = "Analyst and auditor", value = UserExamples.ROLES)))
    @APIResponse(responseCode = "200", description = "The user with its new roles",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = UserDTO.class),
                    examples = @ExampleObject(name = "user", summary = "The user", value = UserExamples.USER)))
    @APIResponse(responseCode = "400", description = "No roles, or an unknown role",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "invalid", summary = "Invalid body",
                            value = UserExamples.ERROR_VALIDATION)))
    @APIResponse(responseCode = "404", description = "No user with this id",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = UserExamples.ERROR_NOT_FOUND)))
    public UserDTO roles(@Parameter(description = CHANGED_ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull RoleAssignmentDTO body, @Context SecurityContext security) {
        return UserMapper.toDTO(users.assignRoles(name(security), id, body.roles()));
    }

    @DELETE
    @Path(ApiPaths.Users.BY_ID)
    @Operation(summary = "Delete a user", description = "An unknown id changes nothing and also answers 204.")
    @APIResponse(responseCode = "204", description = "Deleted (or did not exist)")
    @APIResponse(responseCode = "409", description = "The user still owns projects",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "ownsProjects", summary = "Delete the projects first",
                            value = UserExamples.ERROR_OWNS_PROJECTS)))
    public Response delete(@Parameter(description = CHANGED_ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        users.deleteUser(name(security), id);
        return Response.noContent().build();
    }

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }
}
