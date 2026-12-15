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
package com.merlab.stackflow.adapter.jakarta.usecase;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.usecase.MerLabUseCaseDTO;
import com.merlab.stackflow.contract.usecase.UseCaseExamples;
import com.merlab.stackflow.scenario.UseCaseService;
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

/** {@code /usecases} (GSM8.3, GSM10.3, DISENO_GSM §7): applications that use projects and scenarios. */
@Path(ApiPaths.UseCases.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ANALYST)
@Tag(name = "Use cases", description = "Applications of MerLabCore that solve a problem with projects, scenarios and "
        + "operations of their own. They are stored and checked; they cannot run yet. A use case is personal: only you "
        + "and an ADMIN see it.")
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
                examples = @ExampleObject(name = "forbidden", summary = "A viewer calls /usecases",
                        value = AuthExamples.ERROR_FORBIDDEN)))
public class UseCaseResource {

    private static final String ID = "Id of the use case, from GET /usecases or the answer of POST /usecases";

    private final UseCaseService useCases;

    @Inject
    public UseCaseResource(UseCaseService useCases) {
        this.useCases = useCases;
    }

    @GET
    @Operation(summary = "List my use cases", description = "Ordered by id; an ADMIN gets all. available is false if the "
            + "project or scenario was deleted or you may no longer see it. status is READY when every step could run; "
            + "missing says what is not there.")
    @APIResponse(responseCode = "200", description = "The use cases, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = MerLabUseCaseDTO.class),
                    examples = @ExampleObject(name = "useCases", summary = "Two use cases",
                            value = UseCaseExamples.LIST)))
    public List<MerLabUseCaseDTO> list(@Context SecurityContext security) {
        return useCases.list(name(security), admin(security)).stream().map(UseCaseMapper::toDTO).toList();
    }

    @GET
    @Path(ApiPaths.UseCases.BY_ID)
    @Operation(summary = "Get a use case")
    @APIResponse(responseCode = "200", description = "The use case",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = MerLabUseCaseDTO.class),
                    examples = @ExampleObject(name = "useCase", summary = "The use case",
                            value = UseCaseExamples.USE_CASE)))
    @APIResponse(responseCode = "404", description = "No such use case, or it belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = UseCaseExamples.ERROR_NOT_FOUND)))
    public MerLabUseCaseDTO get(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return UseCaseMapper.toDTO(useCases.get(name(security), admin(security), id));
    }

    @POST
    @Operation(summary = "Create a use case", description = "steps is what runs, in this order. A step "
            + "uses the results of earlier steps by their name, in input. Its kind is SCENARIO (with its own data, so "
            + "without input), PROJECT, RPN, ALGORITHM, SAVE or COMPARE (two results). config has named values for the "
            + "steps that are no scenario. Without steps it is a draft. references and operations are notes and never run. "
            + "The ids come from GET /projects and GET /scenarios.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = MerLabUseCaseDTO.class),
            examples = {
                @ExampleObject(name = "steps", summary = "Ready to run, without projects and scenarios",
                        value = UseCaseExamples.CREATE_STEPS),
                @ExampleObject(name = "idea", summary = "Only an idea, without references",
                        value = UseCaseExamples.CREATE_IDEA),
                @ExampleObject(name = "markets", summary = "Two markets with one program; use your own ids",
                        value = UseCaseExamples.CREATE),
                @ExampleObject(name = "trading", summary = "Two averages of a price; use your own ids",
                        value = UseCaseExamples.CREATE_TRADING),
                @ExampleObject(name = "audio", summary = "Clean and analyze a voice; use your own ids",
                        value = UseCaseExamples.CREATE_AUDIO)}))
    @APIResponse(responseCode = "201", description = "Created",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = MerLabUseCaseDTO.class),
                    examples = @ExampleObject(name = "useCase", summary = "The use case",
                            value = UseCaseExamples.USE_CASE)))
    @APIResponse(responseCode = "400", description = "A field or a step is wrong, or you do not see a "
            + "project or a scenario",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = {
                        @ExampleObject(name = "reference", summary = "Unknown scenario",
                                value = UseCaseExamples.ERROR_REFERENCE),
                        @ExampleObject(name = "step", summary = "A step uses a later result",
                                value = UseCaseExamples.ERROR_STEP)}))
    public Response create(@Valid @NotNull MerLabUseCaseDTO body, @Context SecurityContext security) {
        return Response.status(Response.Status.CREATED)
                .entity(UseCaseMapper.toDTO(useCases.create(name(security), admin(security),
                        UseCaseMapper.toContent(body))))
                .build();
    }

    @PUT
    @Path(ApiPaths.UseCases.BY_ID)
    @Operation(summary = "Change a use case", description = "Replaces everything, also the steps. What was already there "
            + "may stay, also if their project or scenario is gone.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = MerLabUseCaseDTO.class),
            examples = @ExampleObject(name = "update", summary = "Other references; use your own ids",
                    value = UseCaseExamples.UPDATE)))
    @APIResponse(responseCode = "200", description = "Changed",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = MerLabUseCaseDTO.class),
                    examples = @ExampleObject(name = "useCase", summary = "The use case",
                            value = UseCaseExamples.USE_CASE)))
    @APIResponse(responseCode = "400", description = "A field or a step is wrong, or you do not see a "
            + "project or a scenario",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = {
                        @ExampleObject(name = "reference", summary = "Unknown scenario",
                                value = UseCaseExamples.ERROR_REFERENCE),
                        @ExampleObject(name = "step", summary = "A step uses a later result",
                                value = UseCaseExamples.ERROR_STEP)}))
    @APIResponse(responseCode = "404", description = "No such use case, or it belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = UseCaseExamples.ERROR_NOT_FOUND)))
    public MerLabUseCaseDTO update(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull MerLabUseCaseDTO body, @Context SecurityContext security) {
        return UseCaseMapper.toDTO(useCases.update(name(security), admin(security), id,
                UseCaseMapper.toContent(body)));
    }

    @DELETE
    @Path(ApiPaths.UseCases.BY_ID)
    @Operation(summary = "Delete a use case", description = "Its projects and scenarios stay.")
    @APIResponse(responseCode = "204", description = "Deleted")
    @APIResponse(responseCode = "404", description = "No such use case, or it belongs to somebody else",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = UseCaseExamples.ERROR_NOT_FOUND)))
    public Response delete(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        useCases.delete(name(security), admin(security), id);
        return Response.noContent().build();
    }

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }

    private static boolean admin(SecurityContext security) {
        return security.isUserInRole(Roles.ADMIN);
    }
}
