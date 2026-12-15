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
package com.merlab.stackflow.adapter.jakarta.scenario;

import com.merlab.stackflow.adapter.jakarta.auth.AuthResource;
import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.common.PageRequestParams;
import com.merlab.stackflow.contract.scenario.ScenarioDTO;
import com.merlab.stackflow.contract.scenario.ScenarioEntityDTO;
import com.merlab.stackflow.contract.scenario.ScenarioExamples;
import com.merlab.stackflow.scenario.ScenarioManager;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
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
import org.eclipse.microprofile.openapi.annotations.media.SchemaProperty;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** {@code /scenarios} and their data (GSM5.4, DISENO_GSM §4). Thin: {@link ScenarioMapper} converts. */
@Path(ApiPaths.Scenarios.RESOURCE)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed(Roles.ANALYST)
@Tag(name = "Scenarios", description = "The program of a project with data and a configuration. Who sees the project sees "
        + "its scenarios; without a project only you and an ADMIN do. Only its creator and an ADMIN change it.")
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
                examples = @ExampleObject(name = "forbidden", summary = "A viewer calls /scenarios",
                        value = AuthExamples.ERROR_FORBIDDEN)))
public class ScenarioResource {

    private static final String ID = "Id of the scenario, from GET /scenarios or the answer of POST /scenarios";

    private final ScenarioManager scenarios;

    @Inject
    public ScenarioResource(ScenarioManager scenarios) {
        this.scenarios = scenarios;
    }

    @GET
    @Operation(summary = "List the scenarios", description = "Yours and those of your projects, ordered by id; an ADMIN "
            + "gets all.")
    @APIResponse(responseCode = "200", description = "One page of the scenarios, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.OBJECT, properties = {
                        @SchemaProperty(name = "items", type = SchemaType.ARRAY, implementation = ScenarioDTO.class),
                        @SchemaProperty(name = "total", type = SchemaType.INTEGER, format = "int64"),
                        @SchemaProperty(name = "offset", type = SchemaType.INTEGER, format = "int32"),
                        @SchemaProperty(name = "limit", type = SchemaType.INTEGER, format = "int32")}),
                    examples = @ExampleObject(name = "scenarios", summary = "One ready, one draft",
                            value = ScenarioExamples.PAGE)))
    public PageDTO<ScenarioDTO> list(@Parameter(description = "Position of the first scenario, starting at 0")
            @QueryParam("offset") @DefaultValue("" + PageRequestParams.DEFAULT_OFFSET) @PositiveOrZero int offset,
            @Parameter(description = "Scenarios per page, 1 to " + PageRequestParams.MAX_LIMIT)
            @QueryParam("limit") @DefaultValue("" + PageRequestParams.DEFAULT_LIMIT)
            @Min(1) @Max(PageRequestParams.MAX_LIMIT) int limit, @Context SecurityContext security) {
        String name = name(security);
        boolean admin = admin(security);
        return new PageDTO<>(scenarios.list(name, admin, offset, limit).stream().map(ScenarioMapper::toDTO).toList(),
                scenarios.count(name, admin), offset, limit);
    }

    @GET
    @Path(ApiPaths.Scenarios.BY_ID)
    @Operation(summary = "Get a scenario", description = "status is READY if it can be started; otherwise missing tells "
            + "what it needs: projectId, steps, data, a value such as config.cutoff, or data such as signal:12 that is gone "
            + "or no longer lent.")
    @APIResponse(responseCode = "200", description = "The scenario",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ScenarioDTO.class),
                    examples = @ExampleObject(name = "scenario", summary = "It can run",
                            value = ScenarioExamples.SCENARIO)))
    @APIResponse(responseCode = "404", description = "No such scenario, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ScenarioExamples.ERROR_NOT_FOUND)))
    public ScenarioDTO get(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return ScenarioMapper.toDTO(scenarios.get(name(security), admin(security), id));
    }

    @POST
    @Operation(summary = "Create a scenario", description = "Only the name is needed; the rest can come later. Without "
            + "pipelineVersion it keeps the version in use now. data is stored data of yours, or lent in the project; "
            + "the last one lies on top of the stack, above stackSnapshot.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = ScenarioDTO.class),
            examples = {
                @ExampleObject(name = "draft", summary = "Without a project yet",
                        value = ScenarioExamples.CREATE_DRAFT),
                @ExampleObject(name = "project", summary = "A project with a stored signal; use your own ids",
                        value = ScenarioExamples.CREATE)}))
    @APIResponse(responseCode = "201", description = "Created",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ScenarioDTO.class),
                    examples = @ExampleObject(name = "scenario", summary = "It can run",
                            value = ScenarioExamples.SCENARIO)))
    @APIResponse(responseCode = "400", description = "A field is wrong, or the scenario cannot use the data",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "data", summary = "Unknown signal",
                            value = ScenarioExamples.ERROR_DATA)))
    @APIResponse(responseCode = "404", description = "No such project, or you may not see it")
    public Response create(@Valid @NotNull ScenarioDTO body, @Context SecurityContext security) {
        return Response.status(Response.Status.CREATED)
                .entity(ScenarioMapper.toDTO(
                        scenarios.create(name(security), admin(security), ScenarioMapper.toContent(body))))
                .build();
    }

    @PUT
    @Path(ApiPaths.Scenarios.BY_ID)
    @Operation(summary = "Change a scenario", description = "Replaces everything: what you leave out is removed, and the "
            + "data list gets new ids. Without pipelineVersion it takes the version in use now.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = ScenarioDTO.class),
            examples = @ExampleObject(name = "project", summary = "The draft gets its project",
                    value = ScenarioExamples.UPDATE)))
    @APIResponse(responseCode = "200", description = "Changed",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ScenarioDTO.class),
                    examples = @ExampleObject(name = "scenario", summary = "It can run",
                            value = ScenarioExamples.SCENARIO)))
    @APIResponse(responseCode = "400", description = "A field is wrong, or the scenario cannot use the data",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "data", summary = "Unknown signal",
                            value = ScenarioExamples.ERROR_DATA)))
    @APIResponse(responseCode = "403", description = "Somebody else created it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notCreator", summary = "Not yours",
                            value = ScenarioExamples.ERROR_NOT_CREATOR)))
    @APIResponse(responseCode = "404", description = "No such scenario or project, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ScenarioExamples.ERROR_NOT_FOUND)))
    public ScenarioDTO update(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull ScenarioDTO body, @Context SecurityContext security) {
        return ScenarioMapper.toDTO(
                scenarios.update(name(security), admin(security), id, ScenarioMapper.toContent(body)));
    }

    @DELETE
    @Path(ApiPaths.Scenarios.BY_ID)
    @Operation(summary = "Delete a scenario", description = "Its runs go too; the data and the project stay. The owner of "
            + "the project may delete every scenario of it.")
    @APIResponse(responseCode = "204", description = "Deleted")
    @APIResponse(responseCode = "403", description = "Somebody else created it, and the project is not yours",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notCreator", summary = "Not yours",
                            value = ScenarioExamples.ERROR_DELETE)))
    @APIResponse(responseCode = "404", description = "No such scenario, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ScenarioExamples.ERROR_NOT_FOUND)))
    public Response delete(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        scenarios.delete(name(security), admin(security), id);
        return Response.noContent().build();
    }

    @GET
    @Path(ApiPaths.Scenarios.ENTITIES)
    @Operation(summary = "List the data", description = "The same list as data in GET /scenarios/{id}, in its order.")
    @APIResponse(responseCode = "200", description = "The data, possibly none",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(type = SchemaType.ARRAY, implementation = ScenarioEntityDTO.class),
                    examples = @ExampleObject(name = "data", summary = "The dataset is gone",
                            value = ScenarioExamples.DATA_LIST)))
    @APIResponse(responseCode = "404", description = "No such scenario, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ScenarioExamples.ERROR_NOT_FOUND)))
    public List<ScenarioEntityDTO> data(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Context SecurityContext security) {
        return scenarios.get(name(security), admin(security), id).data().stream().map(ScenarioMapper::toDTO).toList();
    }

    @POST
    @Path(ApiPaths.Scenarios.ENTITIES)
    @Operation(summary = "Add data", description = "It lies on top of the rest. ref is signal:, dataset: or file: with the "
            + "id of stored data of yours, or lent in the project.")
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = ScenarioEntityDTO.class),
            examples = @ExampleObject(name = "signal", summary = "A stored signal; use your own id",
                    value = ScenarioExamples.ADD_DATA)))
    @APIResponse(responseCode = "201", description = "Added",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ScenarioEntityDTO.class),
                    examples = @ExampleObject(name = "data", summary = "The signal", value = ScenarioExamples.DATA)))
    @APIResponse(responseCode = "400", description = "The scenario cannot use the data, or has already "
            + ScenarioDTO.MAX_DATA,
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "ref", summary = "Unknown signal",
                            value = ScenarioExamples.ERROR_REF)))
    @APIResponse(responseCode = "403", description = "Somebody else created the scenario",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notCreator", summary = "Not yours",
                            value = ScenarioExamples.ERROR_NOT_CREATOR)))
    @APIResponse(responseCode = "404", description = "No such scenario, or you may not see it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notFound", summary = "Unknown id",
                            value = ScenarioExamples.ERROR_NOT_FOUND)))
    public Response addData(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Valid @NotNull ScenarioEntityDTO body, @Context SecurityContext security) {
        return Response.status(Response.Status.CREATED)
                .entity(ScenarioMapper.toDTO(
                        scenarios.addData(name(security), admin(security), id, ScenarioMapper.toData(body))))
                .build();
    }

    @DELETE
    @Path(ApiPaths.Scenarios.ENTITY)
    @Operation(summary = "Remove data", description = "Takes it off the list; the stored data itself stays.")
    @APIResponse(responseCode = "204", description = "Removed")
    @APIResponse(responseCode = "403", description = "Somebody else created the scenario",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "notCreator", summary = "Not yours",
                            value = ScenarioExamples.ERROR_NOT_CREATOR)))
    @APIResponse(responseCode = "404", description = "No such scenario, or the data is not in it",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = ErrorDTO.class),
                    examples = @ExampleObject(name = "noData", summary = "Not in the list",
                            value = ScenarioExamples.ERROR_NO_DATA)))
    public Response removeData(@Parameter(description = ID) @PathParam(ApiPaths.Params.ID) long id,
            @Parameter(description = "id in the data list, from GET /scenarios/{id}/entities")
            @PathParam(ApiPaths.Params.ENTITY_ID) long entityId, @Context SecurityContext security) {
        scenarios.removeData(name(security), admin(security), id, entityId);
        return Response.noContent().build();
    }

    private static String name(SecurityContext security) {
        return security.getUserPrincipal().getName();
    }

    private static boolean admin(SecurityContext security) {
        return security.isUserInRole(Roles.ADMIN);
    }
}
